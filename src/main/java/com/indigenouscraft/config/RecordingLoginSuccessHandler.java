package com.indigenouscraft.config;

import com.indigenouscraft.service.LoginEventService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionException;

import java.io.IOException;

@Component
public class RecordingLoginSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(RecordingLoginSuccessHandler.class);

    private final LoginEventService loginEvents;

    public RecordingLoginSuccessHandler(LoginEventService loginEvents) {
        this.loginEvents = loginEvents;
        setDefaultTargetUrl("/discovery");
        setAlwaysUseDefaultTargetUrl(true);
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws ServletException, IOException {
        try {
            loginEvents.recordSuccess(authentication.getName());
        } catch (DataAccessException | TransactionException exception) {
            LOGGER.warn("A successful login could not be counted because event storage is unavailable.");
        }
        super.onAuthenticationSuccess(request, response, authentication);
    }
}
