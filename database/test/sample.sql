-- 仅供本机专用空库。请在管理员初始化完成后检查空表，设置 @sample_url 再执行。
SET NAMES utf8mb4;
START TRANSACTION;
UPDATE site_config SET site_name = 'XBlog 本地开发', image_domain = 'images.example.test' WHERE id = 1;
CREATE TEMPORARY TABLE sample_numbers (n INT PRIMARY KEY);
INSERT INTO sample_numbers WITH RECURSIVE seq(n) AS (
  SELECT 1 UNION ALL SELECT n + 1 FROM seq WHERE n < 200
) SELECT n FROM seq;

INSERT INTO sys_user(id, user_name, nick_name, password, type, status, create_time)
SELECT n+1, IF(n=1,'manager',CONCAT('reader',n-1)), IF(n=1,'博客管理员',CONCAT('读者',n-1)),
       (SELECT password FROM sys_user WHERE id=1), IF(n=1,'0','1'), IF(n>11,'1','0'), NOW()
FROM sample_numbers WHERE n<=13;
INSERT INTO sys_user_role(user_id, role_id) SELECT n+1, IF(n=1,3,2) FROM sample_numbers WHERE n<=13;

INSERT INTO blog_category(id,name,status,create_time)
SELECT n,CONCAT('技术分类 ',n),IF(n=8,'1','0'),NOW() FROM sample_numbers WHERE n<=8;
INSERT INTO blog_tag(id,name,create_time)
SELECT n,CONCAT('标签 ',n),NOW() FROM sample_numbers WHERE n<=20;
INSERT INTO blog_article(id,title,content,summary,category_id,status,is_top,view_count,create_by,create_time,update_time)
SELECT n,CONCAT('XBlog 开发笔记 ',n),
       CONCAT('## 本地示例 ',n,'\n\n',REPEAT('开发与测试 ',IF(n=1,500,1)),'\n\n',CHAR(96,96,96),'java\nint i = ',n,';\n',CHAR(96,96,96)),
       '只用于本地验收',1+MOD(n,6),IF(n<=50,'0','1'),IF(n<=3,'1','0'),n*10,2,
       NOW()-INTERVAL n HOUR,NOW()-INTERVAL n HOUR FROM sample_numbers WHERE n<=60;
INSERT INTO blog_article_tag SELECT n,1+MOD(n,18) FROM sample_numbers WHERE n<=60;
INSERT INTO blog_article_tag SELECT n,1+MOD(n+1,18) FROM sample_numbers WHERE n<=20;
INSERT INTO blog_comment(id,article_id,root_id,content,to_comment_id,to_comment_user_id,create_by,create_time)
SELECT n,1+MOD(n-1,50),IF(n<=100,-1,n-100),CONCAT('样例评论 ',n),
       IF(n<=100,-1,n-100),IF(n<=100,-1,3+MOD(n-100,10)),3+MOD(n,10),NOW()-INTERVAL n MINUTE
FROM sample_numbers;
INSERT INTO blog_comment_like(comment_id,user_id,create_time) VALUES (1,3,NOW());
UPDATE blog_comment SET like_count=1 WHERE id=1;
INSERT INTO blog_link(name,address,status,create_time)
SELECT CONCAT('测试友链 ',n),CONCAT('https://example.test/',n),MOD(n,3),NOW()
FROM sample_numbers WHERE n<=15;
UPDATE site_config SET site_logo = @sample_url WHERE id=1;
UPDATE sys_user SET avatar = @sample_url WHERE id BETWEEN 1 AND 14;
UPDATE blog_article SET thumbnail = @sample_url WHERE id BETWEEN 1 AND 59;
UPDATE blog_link SET logo = @sample_url WHERE id BETWEEN 1 AND 15;
COMMIT;
