package com.ims.gatewayauth.notification.listener;

import com.ims.gatewayauth.notification.event.AdminSignupNotificationEvent;
import com.ims.gatewayauth.notification.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class AdminSignupNotificationListener {

    private static final Logger log =
            LoggerFactory.getLogger(AdminSignupNotificationListener.class);

    private final EmailService emailService;

    public AdminSignupNotificationListener(EmailService emailService) {
        this.emailService = emailService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleAdminSignup(
            AdminSignupNotificationEvent event) {

        String subject = "IMS - New ADMIN Signup Approval Required";

        String body = """
                Hello,

                A new ADMIN signup request is waiting for your approval.

                Applicant Details:

                Name: %s
                Email: %s
                Department: %s

                Please log in to the IMS application and review this request.

                You can approve or reject the request from the Admin Approval section.

                Regards,
                IMS Notification System
                """.formatted(
                event.employeeName(),
                event.employeeEmail(),
                event.department()
        );

        try {
            emailService.sendEmail(
                    event.managerEmail(),
                    subject,
                    body
            );

            log.info(
                    "ADMIN signup notification sent to manager: {}",
                    event.managerEmail()
            );

        } catch (Exception exception) {
            log.error(
                    "Failed to send ADMIN signup notification to manager: {}",
                    event.managerEmail(),
                    exception
            );
        }
    }
}