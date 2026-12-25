package com.applicationdesk.application.rag;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Numbered evidence list for prompts: "[1] title\ntext\n\n[2] ..." (citable by number). */
public final class ChunkFormatter {
    private ChunkFormatter() {
    }

    public static String format(List<Chunk> chunks) {
        return IntStream.range(0, chunks.size())
                .mapToObj(i -> "[" + (i + 1) + "] " + chunks.get(i).title() + "\n" + chunks.get(i).text())
                .collect(Collectors.joining("\n\n"));
    }
}
