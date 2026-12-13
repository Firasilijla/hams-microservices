#!/bin/sh
(
    set -eu

    : "${HAMS_BENEFICIARY_DB_PASSWORD:?Set HAMS_BENEFICIARY_DB_PASSWORD}"
    : "${HAMS_DISTRIBUTION_DB_PASSWORD:?Set HAMS_DISTRIBUTION_DB_PASSWORD}"

    beneficiary_password=$(printf '%s' "$HAMS_BENEFICIARY_DB_PASSWORD" | sed "s/'/''/g")
    distribution_password=$(printf '%s' "$HAMS_DISTRIBUTION_DB_PASSWORD" | sed "s/'/''/g")

    MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql --protocol=socket -u root <<SQL
SET SESSION sql_mode = 'NO_BACKSLASH_ESCAPES';

CREATE USER IF NOT EXISTS 'hams_beneficiary'@'%' IDENTIFIED BY '$beneficiary_password';
GRANT SELECT, INSERT ON hams_beneficiary_db.beneficiaries TO 'hams_beneficiary'@'%';

CREATE USER IF NOT EXISTS 'hams_distribution'@'%' IDENTIFIED BY '$distribution_password';
GRANT SELECT, INSERT ON hams_distribution_db.distributions TO 'hams_distribution'@'%';
SQL
)