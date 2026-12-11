package com.fazpramim.account.adapters.web;

import com.fazpramim.account.application.AccountAuthenticationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RefreshTokenControllerTest {
    @Test
    void successfulRefreshReturnsOk() {
        AccountAuthenticationService service = mock(AccountAuthenticationService.class);
        RefreshTokenController controller = new RefreshTokenController(service);

        var response = controller.refresh(mock(HttpServletRequest.class), mock(HttpServletResponse.class));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(service).refresh(org.mockito.ArgumentMatchers.isNull(),
                org.mockito.ArgumentMatchers.any(HttpServletResponse.class));
    }

    @Test
    void successfulLoginReturnsOk() {
        AccountAuthenticationService service = mock(AccountAuthenticationService.class);
        AccountSessionController controller = new AccountSessionController(service);
        LoginRecordDto input = new LoginRecordDto("artist@example.com", "aA12bc");

        var response = controller.login(input, mock(HttpServletResponse.class));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(service).login(eq(input.email()), eq(input.password()),
                org.mockito.ArgumentMatchers.any(HttpServletResponse.class));
    }
}
