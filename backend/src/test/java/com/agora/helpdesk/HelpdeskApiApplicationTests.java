package com.agora.helpdesk;

import com.agora.helpdesk.auth.dto.AuthDtos.AuthResponse;
import com.agora.helpdesk.auth.dto.AuthDtos.LoginRequest;
import com.agora.helpdesk.notification.MailOutboxRepository;
import com.agora.helpdesk.ticket.Priority;
import com.agora.helpdesk.ticket.TicketDtos.AssignmentRequest;
import com.agora.helpdesk.ticket.TicketDtos.TicketCreateRequest;
import com.agora.helpdesk.ticket.TicketDtos.TicketDetailDto;
import com.agora.helpdesk.user.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import com.agora.helpdesk.auth.AuthController;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class HelpdeskApiApplicationTests {

	@Autowired
	private AuthController authController;

	@Autowired
	private AppUserRepository userRepository;

	@Autowired
	private MailOutboxRepository outboxRepository;

	@Autowired
	private com.agora.helpdesk.ticket.TicketRepository ticketRepository;

	@Test
	void contextLoadsAndSeededAccountsAuthenticate() {
		assertThat(userRepository.count()).isGreaterThanOrEqualTo(9);
		ticketRepository.syncReferenceSequence();
		long nextSeq = ticketRepository.nextReferenceNumber();
		assertThat(nextSeq).isGreaterThan(3L);

		AuthResponse superAdminAuth = authController.login(new LoginRequest("superadmin@agora.local", "Agora2026!"));
		assertThat(superAdminAuth.accessToken()).isNotBlank();
		assertThat(superAdminAuth.user().roles()).isNotEmpty();

		AuthResponse clientAuth = authController.login(new LoginRequest("client@acme.fr", "Agora2026!"));
		assertThat(clientAuth.accessToken()).isNotBlank();
		assertThat(clientAuth.user().clientOrgName()).isEqualTo("ACME Industries SA");

		AuthResponse cadrantAuth = authController.login(new LoginRequest("cadrant1@agora.local", "Agora2026!"));
		assertThat(cadrantAuth.accessToken()).isNotBlank();
	}

}
