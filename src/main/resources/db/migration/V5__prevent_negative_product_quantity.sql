ALTER TABLE products
    ADD CONSTRAINT chk_products_quantity_nonnegative CHECK (quantity >= 0);
