package edu.classroom.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** Stores uploaded PDFs on disk under random names (the original name is kept in the DB only). */
@Service
public class FileStorageService {
    private final Path root;

    public FileStorageService(@Value("${app.upload-dir}") String dir) throws IOException {
        this.root = Path.of(dir).toAbsolutePath().normalize();
        Files.createDirectories(root);
    }

    public boolean isEmpty(MultipartFile f) { return f == null || f.isEmpty(); }

    /** @return {storedName, originalName} */
    public String[] storePdf(MultipartFile file) throws IOException {
        String original = file.getOriginalFilename() == null ? "file.pdf" : Path.of(file.getOriginalFilename()).getFileName().toString();
        if (!original.toLowerCase().endsWith(".pdf")) throw new IllegalArgumentException("Only PDF files are allowed.");
        try (InputStream in = file.getInputStream()) {
            byte[] magic = in.readNBytes(5);
            if (!new String(magic, StandardCharsets.ISO_8859_1).equals("%PDF-"))
                throw new IllegalArgumentException("That file is not a valid PDF.");
        }
        String stored = UUID.randomUUID() + ".pdf";
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, root.resolve(stored), StandardCopyOption.REPLACE_EXISTING);
        }
        return new String[] { stored, original };
    }

    public Resource load(String storedName) {
        Path p = root.resolve(storedName).normalize();
        if (!p.startsWith(root) || !Files.exists(p)) throw new IllegalArgumentException("File not found.");
        return new PathResource(p);
    }

    public void deleteQuietly(String storedName) {
        if (storedName == null) return;
        try {
            Path p = root.resolve(storedName).normalize();
            if (p.startsWith(root)) Files.deleteIfExists(p);
        } catch (IOException ignored) { }
    }
}
