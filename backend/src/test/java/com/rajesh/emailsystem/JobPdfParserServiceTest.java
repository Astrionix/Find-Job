package com.rajesh.emailsystem;

import com.rajesh.emailsystem.dto.PdfImportResponse;
import com.rajesh.emailsystem.model.RecruiterContact;
import com.rajesh.emailsystem.model.SmtpSettings;
import com.rajesh.emailsystem.repository.RecruiterContactRepository;
import com.rajesh.emailsystem.service.EmailParserService;
import com.rajesh.emailsystem.service.JobPdfParserService;
import com.rajesh.emailsystem.service.SmtpSettingsService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

class JobPdfParserServiceTest {

    @Test
    void extractsAllSixJavaBackendAndFullstackSectionsWithLocationAndBlocksNovelPatterns() {
        EmailParserService parser = new EmailParserService();
        RecruiterContactRepository contactRepo = Mockito.mock(RecruiterContactRepository.class);
        SmtpSettingsService smtpService = Mockito.mock(SmtpSettingsService.class);

        SmtpSettings settings = new SmtpSettings();
        settings.setBlockedDomains("novelpatterns.com");
        when(smtpService.getOrCreateEntity(any())).thenReturn(settings);
        when(contactRepo.findByUserIdAndEmailIgnoreCase(any(), anyString())).thenReturn(Optional.empty());
        when(contactRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        String samplePdfText = """
                Pan India : Frontend Developer ( All Jobs containing 'Angular | React' )
                frontend.only@ignored.com
                Pan India : Java Backend Developer ( All Jobs containing 'Java|Spring|Backend' but not containing 'Angular | React' )
                iti.mittal@q1tech.com , sruti@people-
                click.com , hr@novelpatterns.com
                Pan India : Fullstack developer Developer ( All Jobs containing 'Java|Spring|Springboot|kafka|hibernate' and containing 'angular|react|spring mvc|ui|javascript|Fullstack| frontend and backend' )
                fullstack.pan@xebia.com
                Shared by BIT Advisory - To Join write to bansalitadvisory@gmail.com for Daily Email
                18
                Delhi NCR Jobs : Fullstack developer Developer ( All Jobs containing 'Java|Spring' and containing 'angular|react' )
                kratika@gitcsindia.com
                Delhi NCR Jobs : Java Backend Developer ( All Jobs containing 'Java|Spring' but not containing 'Angular' )
                info@mathesislabs.com
                Others : Fullstack developer Developer ( All Jobs containing 'Java|Spring|Springboot' and containing 'angular|react|Fullstack' )
                fullstack.other@epam.com
                Others : Java Backend Developer ( All Jobs containing 'Java|Spring' but not containing 'Angular' )
                saif@novelpatterns.com , rathod@silverlinktechnologies.com
                Others : Python ( All Jobs containing 'Python' )
                python@ignored.com
                """;

        JobPdfParserService service = new JobPdfParserService(
                "../email-pdf-days-wise", parser, contactRepo, smtpService);

        PdfImportResponse res = service.parseAndPersist("sample.pdf", samplePdfText, List.of());

        assertEquals(9, res.totalDetected());
        assertEquals(2, res.blockedSkipped());
        assertEquals(7, res.newlyAdded());

        List<RecruiterContact> added = res.addedContacts();
        List<String> addedEmails = added.stream().map(RecruiterContact::getEmail).toList();
        assertTrue(addedEmails.contains("fullstack.pan@xebia.com"));
        assertTrue(addedEmails.contains("fullstack.other@epam.com"));
        assertTrue(addedEmails.contains("sruti@people-click.com"));
        assertFalse(addedEmails.contains("frontend.only@ignored.com"));
        assertFalse(addedEmails.contains("bansalitadvisory@gmail.com"));
        assertFalse(addedEmails.contains("hr@novelpatterns.com"));

        RecruiterContact ncrFullstack = added.stream()
                .filter(c -> c.getEmail().equals("kratika@gitcsindia.com")).findFirst().orElseThrow();
        assertEquals("Delhi NCR", ncrFullstack.getLocation());
        assertEquals("Fullstack (Java)", ncrFullstack.getJobCategory());
        assertNotNull(ncrFullstack.getDatewiseimport());
    }
}
