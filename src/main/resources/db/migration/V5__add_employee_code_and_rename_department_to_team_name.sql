-- Add a separate business identifier for each employee.
-- Keep it nullable because existing employees do not have employee codes yet.

ALTER TABLE employees
    ADD COLUMN employee_code VARCHAR(50) NULL AFTER employee_id;

-- Employee codes must be unique when provided.

ALTER TABLE employees
    ADD CONSTRAINT uk_employees_employee_code UNIQUE (employee_code);

-- Rename department to team_name without losing existing data.

ALTER TABLE employees
    RENAME COLUMN department TO team_name;