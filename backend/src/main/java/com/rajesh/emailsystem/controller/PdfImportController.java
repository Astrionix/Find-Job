package com.rajesh.emailsystem.controller;

import com.rajesh.emailsystem.dto.PdfImportResponse;
import com.rajesh.emailsystem.model.AppUser;
import com.rajesh.emailsystem.security.CurrentUserService;
import com.rajesh.emailsystem.service.JobPdfParserService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/pdf-import")
public class PdfImportController {

    private final JobPdfParserService pdfParserService;
    private final CurrentUserService currentUserService;

    public PdfImportController(JobPdfParserService pdfParserService, CurrentUserService currentUserService) {
        this.pdfParserService = pdfParserService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/folder-files")
    public List<String> listFolderFiles() {
        return pdfParserService.listFolderPdfs();
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public PdfImportResponse uploadDailyPdf(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "categories", required = false) List<String> categories) throws IOException {
        AppUser user = currentUserService.requireCurrentUser();
        return pdfParserService.importFromUploadedPdf(user, file, categories);
    }

    @PostMapping("/from-folder")
    public PdfImportResponse importFromFolder(@RequestBody FolderImportRequest request) throws IOException {
        AppUser user = currentUserService.requireCurrentUser();
        return pdfParserService.importFromFolderFile(user, request.fileName(), request.categories());
    }

    public record FolderImportRequest(String fileName, List<String> categories) {
    }
}
