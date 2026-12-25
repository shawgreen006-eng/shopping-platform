-- 只添加缺少的演示商品，保留已有商品和库存。
INSERT INTO shop.products (name, price, stock, category, description, image_url)
SELECT additions.name, additions.price, additions.stock,
       additions.category, additions.description, additions.image_url
FROM (
    SELECT 'USB-C 扩展坞' AS name, 159.00 AS price, 20 AS stock, '电脑配件' AS category,
           '为笔记本扩展多个常用接口。' AS description, '/products/usb-c-hub.png' AS image_url
    UNION ALL
    SELECT '移动电源', 99.00, 25, '手机配件',
           '便携设计，适合通勤时给手机补电。', '/products/mobile-power-bank.png'
    UNION ALL
    SELECT '显示器', 699.00, 12, '电脑外设',
           '适合学习和办公的桌面显示器。', '/products/monitor.png'
    UNION ALL
    SELECT 'USB 摄像头', 119.00, 18, '电脑外设',
           '带可调节夹具，适合视频会议。', '/products/webcam.png'
) AS additions
WHERE NOT EXISTS (SELECT 1 FROM shop_seed_history WHERE seed_name = 'digital-v1')
AND NOT EXISTS (
    SELECT 1
    FROM shop.products AS existing
    WHERE existing.image_url = additions.image_url OR existing.name = additions.name
);

INSERT INTO shop_seed_history(seed_name)
SELECT 'digital-v1' WHERE NOT EXISTS (SELECT 1 FROM shop_seed_history WHERE seed_name = 'digital-v1');

INSERT INTO shop_categories(name)
SELECT DISTINCT p.category FROM products p
LEFT JOIN shop_categories c ON c.name = p.category
WHERE c.id IS NULL;
