package com.anvith.ai_knowledge_assistant.ingestion.splitter;

import com.knuddels.jtokkit.Encodings;
import com.knuddels.jtokkit.api.Encoding;
import com.knuddels.jtokkit.api.EncodingType;
import com.knuddels.jtokkit.api.IntArrayList;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TextSplitter;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Splits text recursively, with sizes measured in tokens.
 *
 * Step 1: cut at the largest natural boundary that fits. Paragraphs are tried
 * first, then sentences, then lines, then words.
 *
 * Step 2: copy the last tokens of each chunk to the start of the next one, so
 * that text near a cut can be found from either side. This also applies between
 * pages, so all documents passed in one call must come from the same file, in order.
 */
public class RecursiveTokenTextSplitter extends TextSplitter {

    /*
        Sentences come before lines because text extracted from a PDF
        has a line break at the end of almost every printed line.
    */
    private static final List<Pattern> BOUNDARIES = List.of(
            Pattern.compile("\\R[ \\t]*\\R\\s*"),    // paragraph
            Pattern.compile("(?<=[.!?])\\s+"),       // sentence
            Pattern.compile("\\R"),                  // line
            Pattern.compile("\\s+")                  // word
    );

    private final Encoding encoding =
            Encodings.newLazyEncodingRegistry().getEncoding(EncodingType.CL100K_BASE);

    private final int overlapTokens;

    private final int maxNewTokens;

    /**
     * @param chunkSize     maximum tokens in a chunk, including the overlap
     * @param overlapTokens maximum tokens repeated from the previous chunk
     */
    public RecursiveTokenTextSplitter(int chunkSize, int overlapTokens) {

        if (overlapTokens < 0 || overlapTokens >= chunkSize - 1) {
            throw new IllegalArgumentException(
                    "Overlap must be 0 or more, and smaller than the chunk size"
            );
        }

        this.overlapTokens = overlapTokens;

        // One token is kept for the line break between the overlap and the new text
        this.maxNewTokens = overlapTokens == 0 ? chunkSize : chunkSize - overlapTokens - 1;
    }

    @Override
    public List<Document> apply(List<Document> documents) {

        List<Document> chunks = super.apply(documents);

        if (overlapTokens == 0) {
            return chunks;
        }

        List<Document> result = new ArrayList<>();
        String previousText = "";

        for (Document chunk : chunks) {

            String overlap = lastTokens(previousText);
            previousText = chunk.getText();

            result.add(overlap.isEmpty()
                    ? chunk
                    : chunk.mutate().text(overlap + "\n" + chunk.getText()).build());
        }

        return result;
    }

    @Override
    protected List<String> splitText(String text) {

        return splitRecursively(text, 0).stream()
                .map(String::strip)
                .filter(chunk -> !chunk.isEmpty())
                .toList();
    }

    private List<String> splitRecursively(String text, int level) {

        if (countTokens(text) <= maxNewTokens) {
            return List.of(text);
        }

        if (level == BOUNDARIES.size()) {
            return splitInHalf(text);
        }

        List<String> chunks = new ArrayList<>();
        String current = "";

        for (String part : cutAfter(BOUNDARIES.get(level), text)) {

            // Keep filling the current chunk while the next part still fits
            if (countTokens(current + part) <= maxNewTokens) {
                current += part;
                continue;
            }

            if (!current.isEmpty()) {
                chunks.add(current);
            }

            // A part that is too large on its own is cut at the next smaller boundary
            List<String> pieces = splitRecursively(part, level + 1);
            chunks.addAll(pieces.subList(0, pieces.size() - 1));
            current = pieces.get(pieces.size() - 1);
        }

        chunks.add(current);

        return chunks;
    }

    /** Cuts the text after every match, so no character is lost. */
    private List<String> cutAfter(Pattern boundary, String text) {

        List<String> parts = new ArrayList<>();
        Matcher matcher = boundary.matcher(text);
        int start = 0;

        while (matcher.find()) {
            parts.add(text.substring(start, matcher.end()));
            start = matcher.end();
        }

        if (start < text.length()) {
            parts.add(text.substring(start));
        }

        return parts;
    }

    /** Last resort for text without spaces, such as a very long URL. */
    private List<String> splitInHalf(String text) {

        int characters = text.codePointCount(0, text.length());

        if (characters < 2) {
            return List.of(text);
        }

        int middle = text.offsetByCodePoints(0, characters / 2);

        List<String> halves = new ArrayList<>();
        halves.addAll(splitRecursively(text.substring(0, middle), BOUNDARIES.size()));
        halves.addAll(splitRecursively(text.substring(middle), BOUNDARIES.size()));

        return halves;
    }

    /** Returns up to {@code overlapTokens} tokens from the end, starting at a whole word. */
    private String lastTokens(String text) {

        IntArrayList tokens = encoding.encodeOrdinary(text);

        if (tokens.size() <= overlapTokens) {
            return text;
        }

        IntArrayList tail = new IntArrayList(overlapTokens);

        for (int i = tokens.size() - overlapTokens; i < tokens.size(); i++) {
            tail.add(tokens.get(i));
        }

        String decoded = encoding.decode(tail);

        // The first word may be incomplete, so start after the first space
        return decoded.replaceFirst("^\\S*\\s+", "").strip();
    }

    private int countTokens(String text) {
        return encoding.countTokensOrdinary(text);
    }

}
