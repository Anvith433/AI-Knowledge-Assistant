package com.anvith.ai_knowledge_assistant.ingestion.splitter;

import com.knuddels.jtokkit.Encodings;
import com.knuddels.jtokkit.api.Encoding;
import com.knuddels.jtokkit.api.EncodingType;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class RecursiveTokenTextSplitterTest {

    private final Encoding encoding =
            Encodings.newLazyEncodingRegistry().getEncoding(EncodingType.CL100K_BASE);

    @Test
    void shortTextStaysInOneChunk() {
        assertEquals(List.of("Employees get 20 days of leave."),
                split(500, 100, "Employees get 20 days of leave."));
    }

    @Test
    void blankTextGivesNoChunks() {
        assertTrue(split(500, 100, "  \n\n ").isEmpty());
    }

    @Test
    void cutsBetweenParagraphsWhenTheyFit() {
        String first = sentences(1, 5);
        String second = sentences(6, 10);

        assertEquals(List.of(first, second), split(60, 0, first + "\n\n" + second));
    }

    @Test
    void cutsLargeParagraphAtSentencesNotAtLineBreaks() {
        String text = sentences(1, 60).replace("rule number", "rule\nnumber");

        for (String chunk : split(80, 0, text)) {
            assertTrue(chunk.startsWith("This is"), chunk);
            assertTrue(chunk.endsWith("."), chunk);
        }
    }

    @Test
    void repeatsTheEndOfThePreviousChunk() {
        List<String> plain = split(399, 0, sentences(1, 200));
        List<String> overlapped = split(500, 100, sentences(1, 200));

        assertTrue(plain.size() > 1);
        assertEquals(plain.size(), overlapped.size());
        assertEquals(plain.get(0), overlapped.get(0));

        for (int i = 1; i < plain.size(); i++) {
            String chunk = overlapped.get(i);
            assertTrue(chunk.endsWith("\n" + plain.get(i)));

            String overlap = chunk.substring(0, chunk.length() - plain.get(i).length() - 1);
            assertTrue(plain.get(i - 1).endsWith(overlap));

            int tokens = encoding.countTokensOrdinary(overlap);
            assertTrue(tokens > 85 && tokens <= 100, "Overlap was " + tokens + " tokens");
        }
    }

    @Test
    void overlapContinuesAcrossPagesAndKeepsMetadata() {
        List<Document> chunks = new RecursiveTokenTextSplitter(500, 100).split(List.of(
                new Document("Unused leave may be moved", Map.of("page_number", 1)),
                new Document("to the next year.", Map.of("page_number", 2))
        ));

        assertEquals(2, chunks.size());
        assertEquals("Unused leave may be moved\nto the next year.", chunks.get(1).getText());
        assertEquals(1, chunks.get(0).getMetadata().get("page_number"));
        assertEquals(2, chunks.get(1).getMetadata().get("page_number"));
    }

    @Test
    void neverExceedsTheChunkSize() {
        String text = sentences(1, 300) + "\n\n" + "x7Qz".repeat(2000) + "\n" + "नमस्ते 😀 ".repeat(400);

        for (String chunk : split(500, 100, text)) {
            assertTrue(encoding.countTokensOrdinary(chunk) <= 500);
        }
    }

    @Test
    void keepsAllTheText() {
        String text = sentences(1, 120) + "\n\n" + "longword".repeat(500) + "\n" + sentences(121, 200);

        assertEquals(text.replaceAll("\\s", ""),
                String.join("", split(100, 0, text)).replaceAll("\\s", ""));
    }

    @Test
    void rejectsAnOverlapAsLargeAsTheChunk() {
        assertThrows(IllegalArgumentException.class, () -> new RecursiveTokenTextSplitter(100, 100));
    }

    private List<String> split(int chunkSize, int overlap, String text) {
        return new RecursiveTokenTextSplitter(chunkSize, overlap)
                .split(new Document(text))
                .stream()
                .map(Document::getText)
                .toList();
    }

    private static String sentences(int from, int to) {
        return IntStream.rangeClosed(from, to)
                .mapToObj(i -> "This is rule number " + i + " of the policy.")
                .collect(Collectors.joining(" "));
    }

}
