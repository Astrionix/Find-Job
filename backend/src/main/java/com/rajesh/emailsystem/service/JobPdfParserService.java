package com.rajesh.emailsystem.service;

import com.rajesh.emailsystem.dto.PdfImportResponse;
import com.rajesh.emailsystem.model.AppUser;
import com.rajesh.emailsystem.model.RecruiterContact;
import com.rajesh.emailsystem.repository.RecruiterContactRepository;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@Service
public class JobPdfParserService {

    public static final String CAT_PAN_INDIA_JAVA_BACKEND = "PAN_INDIA_JAVA_BACKEND";
    public static final String CAT_PAN_INDIA_FULLSTACK = "PAN_INDIA_FULLSTACK";
    public static final String CAT_DELHI_NCR_JAVA_BACKEND = "DELHI_NCR_JAVA_BACKEND";
    public static final String CAT_DELHI_NCR_FULLSTACK = "DELHI_NCR_FULLSTACK";
    public static final String CAT_OTHERS_JAVA_BACKEND = "OTHERS_JAVA_BACKEND";
    public static final String CAT_OTHERS_FULLSTACK = "OTHERS_FULLSTACK";
    public static final String CAT_REMOTE_WFH_JAVA_BACKEND = "REMOTE_WFH_JAVA_BACKEND";
    public static final String CAT_REMOTE_WFH_FULLSTACK = "REMOTE_WFH_FULLSTACK";

    private static final List<String> DEFAULT_CATEGORIES = List.of(
            CAT_PAN_INDIA_JAVA_BACKEND,
            CAT_PAN_INDIA_FULLSTACK,
            CAT_DELHI_NCR_JAVA_BACKEND,
            CAT_DELHI_NCR_FULLSTACK,
            CAT_OTHERS_JAVA_BACKEND,
            CAT_OTHERS_FULLSTACK
    );

    private static final Map<String, CategorySpec> CATEGORY_SPECS = Map.of(
            CAT_PAN_INDIA_JAVA_BACKEND, new CategorySpec(
                    Pattern.compile("(?:Pan\\s+)?India\\s*:\\s*Java\\s+Backend\\s+Developer", Pattern.CASE_INSENSITIVE),
                    "Pan India", "Java Backend", true),
            CAT_PAN_INDIA_FULLSTACK, new CategorySpec(
                    Pattern.compile("(?:Pan\\s+)?India\\s*:\\s*Fullstack\\s+developer", Pattern.CASE_INSENSITIVE),
                    "Pan India", "Fullstack (Java)", true),
            CAT_DELHI_NCR_JAVA_BACKEND, new CategorySpec(
                    Pattern.compile("Delhi\\s+NCR\\s+Jobs?\\s*:\\s*Java\\s+Backend\\s+Developer", Pattern.CASE_INSENSITIVE),
                    "Delhi NCR", "Java Backend", true),
            CAT_DELHI_NCR_FULLSTACK, new CategorySpec(
                    Pattern.compile("Delhi\\s+NCR\\s+Jobs?\\s*:\\s*Fullstack\\s+developer", Pattern.CASE_INSENSITIVE),
                    "Delhi NCR", "Fullstack (Java)", true),
            CAT_OTHERS_JAVA_BACKEND, new CategorySpec(
                    Pattern.compile("Others\\s*:\\s*Java\\s+Backend\\s+Developer", Pattern.CASE_INSENSITIVE),
                    "Others", "Java Backend", true),
            CAT_OTHERS_FULLSTACK, new CategorySpec(
                    Pattern.compile("Others\\s*:\\s*Fullstack\\s+developer", Pattern.CASE_INSENSITIVE),
                    "Others", "Fullstack (Java)", true),
            CAT_REMOTE_WFH_JAVA_BACKEND, new CategorySpec(
                    Pattern.compile("Remote\\s+WFH\\s+Jobs?\\s*:\\s*Java\\s+Backend\\s+Developer", Pattern.CASE_INSENSITIVE),
                    "Remote WFH", "Java Backend", true),
            CAT_REMOTE_WFH_FULLSTACK, new CategorySpec(
                    Pattern.compile("Remote\\s+WFH\\s+Jobs?\\s*:\\s*Fullstack\\s+developer", Pattern.CASE_INSENSITIVE),
                    "Remote WFH", "Fullstack (Java)", true)
    );

    private static final Pattern SECTION_HEADER_PATTERN = Pattern.compile(
            "(?im)^((?:Pan India|Bengaluru Jobs?|Chennai Jobs?|Delhi NCR Jobs?|Dubai Jobs?|Hyderabad Jobs?|Kolkata Jobs?|Mumbai Pune Jobs?|Mumbai Jobs?|Pune Jobs?|Others|Remote WFH Jobs?|USA)\\s*:\\s*[^\\r\\n]+)");

    private final Path pdfDaysDir;
    private final EmailParserService emailParserService;
    private final RecruiterContactRepository contactRepo;
    private final SmtpSettingsService smtpSettingsService;

    public JobPdfParserService(
            @Value("${app.storage.pdf-days-dir:../email-pdf-days-wise}") String pdfDaysDir,
            EmailParserService emailParserService,
            RecruiterContactRepository contactRepo,
            SmtpSettingsService smtpSettingsService) {
        this.pdfDaysDir = Paths.get(pdfDaysDir).toAbsolutePath().normalize();
        this.emailParserService = emailParserService;
        this.contactRepo = contactRepo;
        this.smtpSettingsService = smtpSettingsService;
    }

    public List<String> listFolderPdfs() {
        try {
            Files.createDirectories(pdfDaysDir);
            try (Stream<Path> files = Files.list(pdfDaysDir)) {
                return files
                        .filter(Files::isRegularFile)
                        .map(p -> p.getFileName().toString())
                        .filter(name -> name.toLowerCase(Locale.ROOT).endsWith(".pdf"))
                        .sorted(Comparator.reverseOrder())
                        .toList();
            }
        } catch (IOException e) {
            return List.of();
        }
    }

    public PdfImportResponse importFromUploadedPdf(AppUser user, MultipartFile file, List<String> categories) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select a non-empty PDF file.");
        }
        String original = StringUtils.cleanPath(
                file.getOriginalFilename() != null ? file.getOriginalFilename() : "daily-jobs.pdf");
        String fileName = Paths.get(original).getFileName().toString();
        if (!fileName.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new IllegalArgumentException("Only .pdf files are supported.");
        }

        byte[] bytes = file.getBytes();
        Files.createDirectories(pdfDaysDir);
        Path archiveTarget = pdfDaysDir.resolve(fileName).normalize();
        if (archiveTarget.startsWith(pdfDaysDir)) {
            Path tempFile = Files.createTempFile(pdfDaysDir, "upload-", ".pdf.tmp");
            try {
                Files.write(tempFile, bytes);
                try {
                    Files.move(tempFile, archiveTarget, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException ex) {
                    Files.move(tempFile, archiveTarget, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(tempFile);
            }
        }

        String rawText = extractSummaryTextFromPdf(bytes);
        return parseAndPersist(user, fileName, rawText, categories);
    }

    public PdfImportResponse importFromFolderFile(AppUser user, String fileName, List<String> categories) throws IOException {
        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("Please specify a PDF file name.");
        }
        Path target = pdfDaysDir.resolve(Paths.get(fileName).getFileName().toString()).normalize();
        if (!target.startsWith(pdfDaysDir) || !Files.exists(target) || !Files.isRegularFile(target)) {
            throw new IllegalArgumentException("PDF file not found in email-pdf-days-wise: " + fileName);
        }
        byte[] bytes = Files.readAllBytes(target);
        String rawText = extractSummaryTextFromPdf(bytes);
        return parseAndPersist(user, target.getFileName().toString(), rawText, categories);
    }

    /**
     * Extracts text from the summary pages of the PDF in stream order so 2-column category cells stay intact.
     */
    public String extractSummaryTextFromPdf(byte[] pdfBytes) throws IOException {
        try (PDDocument doc = Loader.loadPDF(pdfBytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(false);
            stripper.setStartPage(1);
            stripper.setEndPage(Math.min(doc.getNumberOfPages(), 60));
            return stripper.getText(doc);
        }
    }

    public PdfImportResponse parseAndPersist(String fileName, String rawPdfText, List<String> requestedCategories) {
        return parseAndPersist(null, fileName, rawPdfText, requestedCategories);
    }

    public PdfImportResponse parseAndPersist(
            AppUser user,
            String fileName,
            String rawPdfText,
            List<String> requestedCategories) {
        List<String> activeCategories = (requestedCategories == null || requestedCategories.isEmpty())
                ? DEFAULT_CATEGORIES
                : requestedCategories;

        String cleanedText = cleanPdfText(rawPdfText);
        List<SectionSpan> spans = findSectionSpans(cleanedText);

        List<String> matchedSectionNames = new ArrayList<>();
        Map<String, Integer> sectionCounts = new LinkedHashMap<>();
        Map<String, ExtractedMetadata> emailMetadata = new LinkedHashMap<>();

        for (int i = 0; i < spans.size(); i++) {
            SectionSpan span = spans.get(i);
            int blockEnd = (i + 1 < spans.size()) ? spans.get(i + 1).startOffset() : cleanedText.length();
            String block = cleanedText.substring(span.startOffset(), blockEnd);

            int closeParen = block.indexOf(')');
            String conditionHeader = closeParen >= 0 ? block.substring(0, closeParen + 1) : span.header();

            CategorySpec matchedSpec = findMatchingSpec(span.header(), conditionHeader, activeCategories);
            if (matchedSpec == null) {
                continue;
            }

            String emailPart = closeParen >= 0 ? block.substring(closeParen + 1) : block;
            List<String> sectionEmails = emailParserService.extractUniqueEmails(emailPart);
            String shortTitle = shortenHeaderTitle(span.header());
            matchedSectionNames.add(shortTitle);
            sectionCounts.put(shortTitle, sectionEmails.size());

            for (String email : sectionEmails) {
                String lower = email.toLowerCase(Locale.ROOT);
                ExtractedMetadata meta = emailMetadata.computeIfAbsent(lower, k -> new ExtractedMetadata(email));
                meta.locations.add(matchedSpec.locationLabel());
                meta.categories.add(matchedSpec.categoryLabel());
            }
        }

        String blockedDomains = smtpSettingsService.getOrCreateEntity(user).getBlockedDomains();
        List<RecruiterContact> added = new ArrayList<>();
        int duplicates = 0;
        int blocked = 0;

        LocalDate importDate = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        for (ExtractedMetadata meta : emailMetadata.values()) {
            if (emailParserService.isBlockedEmail(meta.originalEmail, blockedDomains, user)) {
                blocked++;
                continue;
            }
            Optional<RecruiterContact> existingOpt = user != null
                    ? contactRepo.findByUserIdAndEmailIgnoreCase(user.getId(), meta.originalEmail)
                    : Optional.empty();
            if (existingOpt.isPresent()) {
                RecruiterContact existing = existingOpt.get();
                String mergedLoc = mergeTags(existing.getLocation(), meta.locations);
                String mergedCat = mergeTags(existing.getJobCategory(), meta.categories);
                boolean needsDateBackfill = existing.getDatewiseimport() == null;
                if (!Objects.equals(existing.getLocation(), mergedLoc)
                        || !Objects.equals(existing.getJobCategory(), mergedCat)
                        || needsDateBackfill) {
                    existing.setLocation(mergedLoc);
                    existing.setJobCategory(mergedCat);
                    if (needsDateBackfill) {
                        existing.setDatewiseimport(importDate);
                    }
                    contactRepo.save(existing);
                }
                duplicates++;
                continue;
            }
            RecruiterContact contact = emailParserService.buildContactFromEmail(meta.originalEmail);
            contact.setUser(user);
            contact.setLocation(String.join(", ", meta.locations));
            contact.setJobCategory(String.join(", ", meta.categories));
            contact.setDatewiseimport(importDate);
            try {
                added.add(contactRepo.save(contact));
            } catch (DataIntegrityViolationException ex) {
                duplicates++;
            }
        }

        return new PdfImportResponse(
                fileName,
                matchedSectionNames,
                sectionCounts,
                emailMetadata.size(),
                added.size(),
                duplicates,
                blocked,
                added
        );
    }

    private CategorySpec findMatchingSpec(String header, String conditionHeader, List<String> activeCategories) {
        for (String key : activeCategories) {
            CategorySpec spec = CATEGORY_SPECS.get(key);
            if (spec != null && spec.headerPattern().matcher(header).find()) {
                if (!spec.requireJavaInCondition()
                        || conditionHeader.toLowerCase(Locale.ROOT).contains("java")) {
                    return spec;
                }
            }
        }
        return null;
    }

    private String mergeTags(String existingCsv, Set<String> newTags) {
        Set<String> merged = new LinkedHashSet<>();
        if (existingCsv != null && !existingCsv.isBlank()) {
            for (String token : existingCsv.split(",")) {
                String t = token.trim();
                if (!t.isEmpty() && !t.equalsIgnoreCase("Sample Sheet") && !t.equalsIgnoreCase("Manual")) {
                    merged.add(t);
                }
            }
        }
        merged.addAll(newTags);
        return String.join(", ", merged);
    }

    private String cleanPdfText(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        String[] lines = raw.split("\\r?\\n");
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.startsWith("Shared by BIT Advisory")
                    || trimmed.startsWith("This document is for Subscribed Members")
                    || trimmed.startsWith("For exclusive Job Related")
                    || trimmed.startsWith("For exclusive job-related")
                    || trimmed.matches("\\d{1,3}")) {
                continue;
            }
            sb.append(line).append('\n');
        }
        String text = sb.toString();
        text = text.replaceAll("-\\s*\\r?\\n\\s*", "-");
        text = text.replaceAll("@\\s+", "@");
        return text;
    }

    private List<SectionSpan> findSectionSpans(String text) {
        List<SectionSpan> spans = new ArrayList<>();
        Matcher matcher = SECTION_HEADER_PATTERN.matcher(text);
        while (matcher.find()) {
            spans.add(new SectionSpan(matcher.group(1).trim(), matcher.start()));
        }
        return spans;
    }

    private String shortenHeaderTitle(String header) {
        int paren = header.indexOf('(');
        return (paren > 0 ? header.substring(0, paren) : header).trim();
    }

    private record CategorySpec(
            Pattern headerPattern,
            String locationLabel,
            String categoryLabel,
            boolean requireJavaInCondition) {
    }

    private record SectionSpan(String header, int startOffset) {
    }

    private static class ExtractedMetadata {
        final String originalEmail;
        final Set<String> locations = new LinkedHashSet<>();
        final Set<String> categories = new LinkedHashSet<>();

        ExtractedMetadata(String originalEmail) {
            this.originalEmail = originalEmail;
        }
    }
}
