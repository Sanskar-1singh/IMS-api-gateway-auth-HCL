
package com.ims.gatewayauth.approval.dto;

import jakarta.validation.constraints.Size;

public record ApprovalDecisionRequest(

        @Size(max = 500, message = "Comments cannot exceed 500 characters")
        String comments

) {
}
