-- 好物商店 · 商品目录扩充练习（MySQL 8）
-- 在 DBeaver 中逐条选中执行。第 1 和第 3 步只查询，第 2 步会写入 shop.products。
-- 假设当前 10 款来自初始脚本及 catalog_additions.sql。演示价格单位为元。
-- 第 1 步：核对现有商品数和商品名。
SELECT category, COUNT(*) AS product_count,
       GROUP_CONCAT(name ORDER BY id SEPARATOR '、') AS product_names
FROM shop.products
GROUP BY category
ORDER BY category;

-- 第 2 步：从 INSERT 到分号是一个完整语句。按名称跳过已有商品，不修改已有价格和库存。
-- id 由数据库生成。图片未就绪，image_url 先用空字符串，让页面显示“暂无图片”。
INSERT INTO shop.products (name, price, stock, category, description, image_url)
SELECT candidate.name, candidate.price, candidate.stock, candidate.category, candidate.description, ''
FROM (
    SELECT '轻薄智能手机' AS name, 1599.00 AS price, 16 AS stock, '手机数码' AS category, '轻薄机身，适合日常通勤和拍照。' AS description
    UNION ALL SELECT '小屏智能手机', 1299.00, 8, '手机数码', '小巧机身，方便单手操作。'
    UNION ALL SELECT '学习平板电脑', 1899.00, 12, '手机数码', '宽屏显示，方便分屏阅读和记笔记。'
    UNION ALL SELECT '电子书阅读器', 599.00, 10, '手机数码', '墨水屏搭配可调阅读灯，适合阅读电子书。'
    UNION ALL SELECT '运动智能手表', 399.00, 22, '手机数码', '记录步数和跑步时间，支持消息提醒。'
    UNION ALL SELECT '绘图板', 249.00, 9, '电脑外设', '配有压感笔，适合插画和手写批注。'
    UNION ALL SELECT '无线数字键盘', 79.00, 16, '电脑外设', '独立数字键区，方便录入表格数据。'
    UNION ALL SELECT '头戴式降噪耳机', 459.00, 13, '音频设备', '包耳式软垫，适合自习和通勤。'
    UNION ALL SELECT '双声道桌面音箱', 159.00, 17, '音频设备', '左右双箱设计，适合电脑桌面使用。'
    UNION ALL SELECT '便携蓝牙音箱', 129.00, 20, '音频设备', '小巧机身配挂绳，便于随身携带。'
    UNION ALL SELECT 'USB 桌面麦克风', 229.00, 11, '音频设备', '附带桌面支架，适合网课和语音录制。'
    UNION ALL SELECT '有线入耳式耳机', 49.90, 35, '音频设备', '配有线控和麦克风，无需充电。'
    UNION ALL SELECT 'USB-C 编织数据线', 29.90, 50, '手机配件', '一米编织线，支持充电和数据传输。'
    UNION ALL SELECT '磁吸无线充电座', 139.00, 14, '手机配件', '适配支持磁吸无线充电的手机，可竖放使用。'
    UNION ALL SELECT '折叠桌面手机支架', 35.00, 30, '手机配件', '可折叠收纳，观看视频时可调整角度。'
    UNION ALL SELECT '手机拍摄三脚架', 69.90, 19, '手机配件', '带手机夹和伸缩支杆，方便拍摄合影。'
    UNION ALL SELECT '移动固态硬盘 1TB', 499.00, 10, '电脑配件', '便携式存储设备，适合备份照片和课程资料。'
    UNION ALL SELECT '双槽读卡器', 39.90, 26, '电脑配件', '可读取 SD 卡和 microSD 卡。'
    UNION ALL SELECT '笔记本内胆包', 79.90, 21, '电脑配件', '适合 14 英寸笔记本，内层带软垫。'
    UNION ALL SELECT '笔记本散热底座', 119.00, 12, '电脑配件', '双风扇搭配金属网面，适合长时间使用电脑。'
) AS candidate
LEFT JOIN shop.products AS existing ON existing.name = candidate.name
WHERE existing.id IS NULL;

-- 第 3 步：按分类查看款数和待补图数量，最后一行是合计。
SELECT COALESCE(category, '合计') AS category_name, COUNT(*) AS product_count,
       SUM(CASE WHEN COALESCE(image_url, '') = '' THEN 1 ELSE 0 END) AS missing_images
FROM shop.products
GROUP BY category WITH ROLLUP;
