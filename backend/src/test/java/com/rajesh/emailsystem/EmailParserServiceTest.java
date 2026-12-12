package com.rajesh.emailsystem;

import com.rajesh.emailsystem.model.RecruiterContact;
import com.rajesh.emailsystem.service.EmailParserService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EmailParserServiceTest {

    private final EmailParserService parser = new EmailParserService();

    @Test
    void extractsAndDeduplicatesEmailsCaseInsensitively() {
        String raw = "Iti.Mittal@q1tech.com , hr@creativesolutiontech.in, iti.mittal@q1tech.com;\n"
                + "dandu.1@accelgrowthtech.com  ashwinikimpactinfotech@gmail.com.";

        List<String> emails = parser.extractUniqueEmails(raw);
        assertEquals(4, emails.size());
        assertEquals("Iti.Mittal@q1tech.com", emails.get(0));
        assertEquals("ashwinikimpactinfotech@gmail.com", emails.get(3));
    }

    @Test
    void infersNameAndCleanCompanyBetweenAtAndTld() {
        RecruiterContact named = parser.buildContactFromEmail("Iti.Mittal@q1tech.com");
        assertEquals("Iti", named.getFirstName());
        assertEquals("Q1tech", named.getCompanyName());

        RecruiterContact indianDomain = parser.buildContactFromEmail("hr@aethercoretechnologies.in");
        assertEquals("Hiring Team", indianDomain.getFirstName());
        assertEquals("Aethercoretechnologies", indianDomain.getCompanyName());

        RecruiterContact netDomain = parser.buildContactFromEmail("hardeep.singh@sysintelli.net");
        assertEquals("Hardeep", netDomain.getFirstName());
        assertEquals("Sysintelli", netDomain.getCompanyName());

        RecruiterContact multiTld = parser.buildContactFromEmail("Priyanka.b@connectio.co.in");
        assertEquals("Priyanka", multiTld.getFirstName());
        assertEquals("Connectio", multiTld.getCompanyName());

        RecruiterContact hrPrefixed = parser.buildContactFromEmail("hr.vaibhavi@sudhakamalitsolutions.com");
        assertEquals("Vaibhavi", hrPrefixed.getFirstName());

        RecruiterContact freeMail = parser.buildContactFromEmail("hireconnect.team@gmail.com");
        assertEquals("Hiring Team", freeMail.getFirstName());
        assertEquals("", freeMail.getCompanyName());
    }

    @Test
    void blocksNovelPatternsEmailsAfterAt() {
        assertTrue(parser.isBlockedEmail("hr@novelpatterns.com", "novelpatterns.com"));
        assertTrue(parser.isBlockedEmail("HR@NOVELPATTERNS.COM", ""));
        assertTrue(parser.isBlockedEmail("careers@sub.novelpatterns.com", null));
        assertTrue(parser.isBlockedEmail("recruiter@novelpatterns.com.in", null));
        assertTrue(parser.isBlockedEmail("team@india-novelpatterns.com", null));
        assertFalse(parser.isBlockedEmail("novelpatterns.com@othercompany.com", "novelpatterns.com"));
        assertFalse(parser.isBlockedEmail("hr@xebia.com", "novelpatterns.com"));
    }
}
