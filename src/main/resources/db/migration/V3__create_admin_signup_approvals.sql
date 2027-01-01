CREATE TABLE admin_signup_approvals (
    approval_id BIGINT AUTO_INCREMENT PRIMARY KEY,

    employee_id BIGINT NOT NULL,
    manager_id BIGINT NOT NULL,

    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

    comments VARCHAR(500),

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    decided_at DATETIME NULL,

    CONSTRAINT fk_admin_approval_employee
        FOREIGN KEY (employee_id)
        REFERENCES employees(employee_id),

    CONSTRAINT fk_admin_approval_manager
        FOREIGN KEY (manager_id)
        REFERENCES employees(employee_id),

    CONSTRAINT chk_admin_approval_status
        CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED'))
);

CREATE INDEX idx_admin_approval_manager_status
    ON admin_signup_approvals(manager_id, status);

CREATE INDEX idx_admin_approval_employee
    ON admin_signup_approvals(employee_id);