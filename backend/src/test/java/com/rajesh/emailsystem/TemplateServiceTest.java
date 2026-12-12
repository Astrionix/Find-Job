package com.rajesh.emailsystem;

import com.rajesh.emailsystem.dto.PreviewResponse;
import com.rajesh.emailsystem.model.EmailTemplateConfig;
import com.rajesh.emailsystem.model.RecruiterContact;
import com.rajesh.emailsystem.repository.EmailTemplateConfigRepository;
import com.rajesh.emailsystem.service.TemplateService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.*;

class TemplateServiceTest {

    @Test
    void rendersPersonalizedAndFallbackCompanyPhrases() {
        EmailTemplateConfigRepository repo = Mockito.mock(EmailTemplateConfigRepository.class);
        TemplateService service = new TemplateService(repo);

        EmailTemplateConfig config = new EmailTemplateConfig();
        config.setSubjectTemplate(TemplateService.DEFAULT_SUBJECT);
        config.setBodyTemplate(TemplateService.DEFAULT_BODY);
        config.setTargetRole("Java Developer");
        config.setYearsExperience("4+ years");
        config.setSenderName("Rajesh Kumar Chaudhari");
        config.setSenderPhone("+91-8503042474");
        config.setSenderEmail("rajeshkumar76249@gmail.com");

        RecruiterContact c1 = new RecruiterContact();
        c1.setEmail("shubham@i-qode.com");
        c1.setFirstName("Shubham");
        c1.setCompanyName("I-Qode");

        PreviewResponse r1 = service.renderForContact(c1, config);
        assertTrue(r1.body().contains("Hi Shubham,"));
        assertTrue(r1.body().contains("Java Developer opportunities at I-Qode."));
        assertTrue(r1.body().contains("With 4+ years of hands-on experience"));
        assertTrue(r1.body().contains("Apache Kafka"));

        RecruiterContact c2 = new RecruiterContact();
        c2.setEmail("hr@gmail.com");
        c2.setFirstName("Hiring Team");
        c2.setCompanyName("");

        PreviewResponse r2 = service.renderForContact(c2, config);
        assertTrue(r2.body().contains("Hi Hiring Team,"));
        assertTrue(r2.body().contains("Java Developer opportunities with your organization."));
    }
}
