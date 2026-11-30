CREATE UNIQUE INDEX IF NOT EXISTS ux_inventory_sku_code ON t_inventory (sku_code) WHERE sku_code IS NOT NULL;
