package com.rajesh.emailsystem;

import com.rajesh.emailsystem.model.*;
import com.rajesh.emailsystem.repository.AppUserRepository;
import com.rajesh.emailsystem.repository.ScheduledCampaignRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@TestPropertySource(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
class SchedulerRepositoryTest {

    @Autowired
    private AppUserRepository userRepo;

    @Autowired
    private ScheduledCampaignRepository scheduleRepo;

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void loadsDueScheduleWithEagerUserOutsideSession() {
        AppUser user = new AppUser();
        user.setUsername("schedtest@example.com");
        user.setPasswordHash("hash");
        user.setRole(UserRole.USER);
        user.setStatus(AccountStatus.ACTIVE);
        user = userRepo.save(user);

        ScheduledCampaign s = new ScheduledCampaign();
        s.setUser(user);
        s.setScheduleName("Test Due Job");
        s.setScheduleType(ScheduleType.ONE_TIME);
        s.setEnabled(true);
        s.setNextRunAt(Instant.now().minusSeconds(60));
        scheduleRepo.save(s);

        List<ScheduledCampaign> due = scheduleRepo.findByEnabledTrueAndNextRunAtLessThanEqual(Instant.now());
        assertFalse(due.isEmpty());
        AppUser loadedOwner = due.get(0).getUser();
        assertNotNull(loadedOwner);
        // Must not throw LazyInitializationException outside transaction
        assertEquals(AccountStatus.ACTIVE, loadedOwner.getStatus());
        assertEquals("schedtest@example.com", loadedOwner.getUsername());
    }
}
