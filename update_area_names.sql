USE UrbanWaste;

-- Replace generic area labels with realistic Chennai locality names.
-- This updates only the display-name column; area IDs and relationships remain unchanged.
UPDATE areas
SET area_name = CASE area_id
    WHEN 1 THEN 'Sholinganallur'
    WHEN 2 THEN 'Navalur'
    WHEN 3 THEN 'Semmenchery'
    WHEN 4 THEN 'Perumbakkam'
    WHEN 5 THEN 'Siruseri'
    ELSE area_name
END
WHERE area_id IN (1, 2, 3, 4, 5);

SELECT area_id, area_name
FROM areas
ORDER BY area_id;
