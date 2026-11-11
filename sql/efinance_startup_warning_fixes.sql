-- Licensed to the Apache Software Foundation (ASF) under one
-- or more contributor license agreements.  See the NOTICE file
-- distributed with this work for additional information
-- regarding copyright ownership.  The ASF licenses this file
-- to you under the Apache License, Version 2.0 (the
-- "License"); you may not use this file except in compliance
-- with the License.  You may obtain a copy of the License at
--
-- http://www.apache.org/licenses/LICENSE-2.0
--
-- Unless required by applicable law or agreed to in writing,
-- software distributed under the License is distributed on an
-- "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
-- KIND, either express or implied.  See the License for the
-- specific language governing permissions and limitations
-- under the License.

-- Migration for existing PostgreSQL databases (2026-11-11).
-- Fresh databases are created from entitydef/entitymodel.xml and do not
-- need this script. Run it once with OFBiz stopped.
--
-- The entity field names are unchanged; only the column names are changed
-- so they are not SQL reserved words.

DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
         WHERE table_schema = 'public' AND table_name = 'ef_form_field' AND column_name = 'label'
    ) THEN
        ALTER TABLE ef_form_field RENAME COLUMN label TO field_label;
    END IF;
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
         WHERE table_schema = 'public' AND table_name = 'ef_consent_document' AND column_name = 'version'
    ) THEN
        ALTER TABLE ef_consent_document RENAME COLUMN version TO doc_version;
    END IF;
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
         WHERE table_schema = 'public' AND table_name = 'ef_consent_document' AND column_name = 'language'
    ) THEN
        ALTER TABLE ef_consent_document RENAME COLUMN language TO doc_language;
    END IF;
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
         WHERE table_schema = 'public' AND table_name = 'ef_idempotency_record' AND column_name = 'operation'
    ) THEN
        ALTER TABLE ef_idempotency_record RENAME COLUMN operation TO operation_code;
    END IF;
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
         WHERE table_schema = 'public' AND table_name = 'ef_rate_limit_bucket' AND column_name = 'scope'
    ) THEN
        ALTER TABLE ef_rate_limit_bucket RENAME COLUMN scope TO rate_scope;
    END IF;
END $$;
