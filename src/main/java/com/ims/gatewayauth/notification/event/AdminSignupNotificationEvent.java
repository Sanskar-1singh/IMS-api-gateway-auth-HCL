package com.ims.gatewayauth.notification.event;

public record AdminSignupNotificationEvent(
        String managerEmail,
        String employeeName,
        String employeeEmail,
        String department
) {
}