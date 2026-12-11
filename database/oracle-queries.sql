-- Run as application schema owner; read-only diagnostic queries.
SELECT logical_key, enabled_flag, updated_at FROM rp_api_source ORDER BY logical_key;
SELECT logical_key, source_id, updated_at FROM rp_report ORDER BY source_id, logical_key;
SELECT logical_key, catalog_group_id, updated_at FROM rp_report_published ORDER BY logical_key;
SELECT report_id, version_number, updated_at FROM rp_report_version ORDER BY report_id, version_number;
SELECT logical_key, enabled_flag, updated_at FROM rp_parameter_type ORDER BY logical_key;
SELECT logical_key, updated_at, JSON_VALUE(payload,'$.revision' RETURNING NUMBER) AS cache_revision FROM rp_app_config;
SELECT updated_at, JSON_VALUE(payload,'$.actor') AS actor, JSON_VALUE(payload,'$.action') AS action, JSON_VALUE(payload,'$.target') AS target
FROM rp_audit_log ORDER BY updated_at DESC FETCH FIRST 100 ROWS ONLY;
SELECT updated_at, target_id, JSON_VALUE(payload,'$.status') AS status, JSON_VALUE(payload,'$.durationMs' RETURNING NUMBER) AS duration_ms,
 JSON_VALUE(payload,'$.bytes' RETURNING NUMBER) AS bytes, JSON_VALUE(payload,'$.format') AS format
FROM rp_execution_log ORDER BY updated_at DESC FETCH FIRST 100 ROWS ONLY;
SELECT updated_at, target_id, JSON_VALUE(payload,'$.status') AS status, JSON_VALUE(payload,'$.action') AS action
FROM rp_sync_log ORDER BY updated_at DESC FETCH FIRST 100 ROWS ONLY;
