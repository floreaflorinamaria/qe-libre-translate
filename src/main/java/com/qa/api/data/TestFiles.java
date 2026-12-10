package com.qa.api.data;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class TestFiles {

    private TestFiles() {
    }

    public static File withContent(String extension, String content) {
        try {
            Path p = Files.createTempFile(TestData.unique("lt"), extension);
            Files.writeString(p, content);
            p.toFile().deleteOnExit();
            return p.toFile();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
