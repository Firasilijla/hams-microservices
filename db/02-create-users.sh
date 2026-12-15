#!/bin/sh
(
    set -eu

    : "${HAMS_BENEFICIARY_DB_PASSWORD:?Set HAMS_BENEFICIARY_DB_PASSWORD}"
    : "${HAMS_DISTRIBUTION_DB_PASSWORD:?Set HAMS_DISTRIBUTION_DB_PASSWORD}"

    beneficiary_password=$(printf '%s' "$HAMS_BENEFICIARY_DB_PASSWORD" | sed "s/'/''/g")
    distribution_password=$(printf '%s' "$HAMS_DISTRIBUTION_DB_PASSWORD" | sed "s/'/''/g")

    identity_password=$(printf '%s' "${HAMS_IDENTITY_DB_PASSWORD:?Set HAMS_IDENTITY_DB_PASSWORD}" | sed "s/'/''/g")
    program_password=$(printf '%s' "${HAMS_PROGRAM_DB_PASSWORD:?Set HAMS_PROGRAM_DB_PASSWORD}" | sed "s/'/''/g")
    reporting_password=$(printf '%s' "${HAMS_REPORTING_DB_PASSWORD:?Set HAMS_REPORTING_DB_PASSWORD}" | sed "s/'/''/g")

    MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql --protocol=socket -u root <<SQL
SET SESSION sql_mode = 'NO_BACKSLASH_ESCAPES';

CREATE USER IF NOT EXISTS 'hams_beneficiary'@'%' IDENTIFIED BY '$beneficiary_password';
GRANT SELECT, INSERT, UPDATE ON hams_beneficiary_db.beneficiaries TO 'hams_beneficiary'@'%';

CREATE USER IF NOT EXISTS 'hams_distribution'@'%' IDENTIFIED BY '$distribution_password';
GRANT SELECT, INSERT, UPDATE ON hams_distribution_db.distributions TO 'hams_distribution'@'%';
GRANT SELECT, INSERT, UPDATE ON hams_distribution_db.distribution_lists TO 'hams_distribution'@'%';
GRANT SELECT, INSERT, UPDATE ON hams_distribution_db.distribution_list_items TO 'hams_distribution'@'%';
CREATE USER IF NOT EXISTS 'hams_identity'@'%' IDENTIFIED BY '$identity_password';
GRANT SELECT, INSERT, UPDATE, DELETE ON hams_identity_db.staff_accounts TO 'hams_identity'@'%';
CREATE USER IF NOT EXISTS 'hams_program'@'%' IDENTIFIED BY '$program_password';
GRANT SELECT, INSERT, UPDATE ON hams_program_db.assistance_programs TO 'hams_program'@'%';
CREATE USER IF NOT EXISTS 'hams_reporting'@'%' IDENTIFIED BY '$reporting_password';
GRANT SELECT, INSERT, UPDATE ON hams_reporting_db.data_quality_issues TO 'hams_reporting'@'%';
SQL
)
