package com.celerix.blog.core.document;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.util.List;

@Data
@Document(indexName = "blog_article")
public class ArticleEsDoc {

    @Id
    private Long id;

    // --- 全文检索字段 (需要分词) ---

    @Field(type = FieldType.Text, analyzer = "ik_max_word", searchAnalyzer = "ik_smart")
    private String title;

    @Field(type = FieldType.Text, analyzer = "ik_max_word", searchAnalyzer = "ik_smart")
    private String summary;

    @Field(type = FieldType.Text, analyzer = "ik_max_word", searchAnalyzer = "ik_smart")
    private String content;

    // 分类名：建议作为 Text 以支持分词检索（比如搜 "后端"，能搜出 "后端开发" 分类的文章）
    @Field(type = FieldType.Text, analyzer = "ik_max_word", searchAnalyzer = "ik_smart")
    private String categoryName;

    // --- 精确匹配与过滤字段 (绝对不能分词) ---

    @Field(type = FieldType.Text, analyzer = "ik_max_word", searchAnalyzer = "ik_smart")
    private List<String> tags;

    // 取决于status类型：状态必须是 Keyword（字符串） 或 Integer（数字），用于 term filter 严格过滤
    @Field(type = FieldType.Keyword)
    private String status; // 0-已发布，1-草稿

    // --- 数值与展示字段 ---

    @Field(type = FieldType.Long)
    private Long viewCount;

    // 强烈建议加上创建时间，用于搜索结果的 "按最新发布" 排序
    @Field(type = FieldType.Date, format = {}, pattern = "yyyy-MM-dd HH:mm:ss")
    private String createTime;
}