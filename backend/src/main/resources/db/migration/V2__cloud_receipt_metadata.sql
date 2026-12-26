ALTER TABLE receipts ADD COLUMN IF NOT EXISTS storage_key VARCHAR(512);
ALTER TABLE receipts ADD COLUMN IF NOT EXISTS storage_provider VARCHAR(32);
ALTER TABLE receipts ADD COLUMN IF NOT EXISTS bucket_name VARCHAR(128);

UPDATE receipts
SET storage_key = stored_name,
    storage_provider = 'LOCAL'
WHERE storage_key IS NULL;

CREATE INDEX IF NOT EXISTS idx_products_user_id ON products(user_id);
CREATE INDEX IF NOT EXISTS idx_receipts_product_id ON receipts(product_id);
CREATE INDEX IF NOT EXISTS idx_repairs_product_id ON repairs(product_id);
