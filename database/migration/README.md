# 数据库迁移

本地 Compose 将根目录 init_db.sql 直接挂载为 V001__initial_schema.sql。该文件包含建库语句，固定使用 xblog_db，仅适用于新库。不要再编辑已应用的版本。

从 V002__description.sql 起在此目录增量提交。测试样例放在相邻的 test 目录，禁止使用 Flyway 迁移写入样例。已有线上库须单独备份、核对结构并制定基线，不要自动执行 V001 或开启 baselineOnMigrate。
