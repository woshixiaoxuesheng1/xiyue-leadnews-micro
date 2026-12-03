package com.xiyue.common.swagger;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import springfox.documentation.builders.ApiInfoBuilder;
import springfox.documentation.builders.PathSelectors;
import springfox.documentation.builders.RequestHandlerSelectors;
import springfox.documentation.service.ApiInfo;
import springfox.documentation.service.Contact;
import springfox.documentation.spi.DocumentationType;
import springfox.documentation.spring.web.plugins.Docket;
import springfox.documentation.swagger2.annotations.EnableSwagger2;

@Configuration
@EnableSwagger2
public class SwaggerConfiguration {

    /**@Bean
     * IOC控制反转
     * 调用该类时spring自动将返回的对象注入到spring容器中
     * DI依赖注入
     * 使用@AutoWeird将容器中的对象注入到所需的对象
     */
    @Bean
    // 配置 Swagger 如何扫描和展示接口
    public Docket buildDocket() {
        return new Docket(DocumentationType.SWAGGER_2)
                .apiInfo(buildApiInfo())
                .select()
                // 要扫描的API(Controller)基础包
                .apis(RequestHandlerSelectors.basePackage("com.xiyue"))
                .paths(PathSelectors.any())
                .build();
    }

    // 配置 API 文档本身的基本信息
    private ApiInfo buildApiInfo() {
        Contact contact = new Contact("习悦","","");
        return new ApiInfoBuilder()
                .title("习悦头条-平台管理API文档")
                .description("习悦头条后台api")
                .contact(contact)
                .version("1.0.0").build();
    }
}
