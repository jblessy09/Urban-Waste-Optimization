USE UrbanWaste;

-- Your existing assistance_requests table already has all columns required
-- by the driver-to-driver assistance feature. No ALTER TABLE is needed.
-- Its primary key is assistance_id (not request_id).

DESCRIBE assistance_requests;
SELECT * FROM assistance_requests ORDER BY assistance_id;
