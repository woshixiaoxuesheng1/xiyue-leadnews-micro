package com.xiyue.app.gateway.filter;


import com.xiyue.app.gateway.utils.AppJwtUtil;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
@Slf4j
public class AuthorizeFilter implements Ordered, GlobalFilter {

    /**
     * 游客可匿名访问的接口（首页信息流、文章详情、评论列表、频道列表）。
     * 用 contains 匹配是为了兼容网关 StripPrefix 前后两种路径形态：
     * /article/api/v1/article/load 与 /api/v1/article/load 都能命中。
     * 注意：/api/v1/article/load 会一并放行 loadmore、loadnew、load_article_info、load_article_behavior，
     * 这几个都是只读接口，符合预期；写接口（save、collection_behavior 等）仍需登录。
     */
    private static final String[] ANONYMOUS_URIS = {
            "/login",
            "/api/v1/article/load",
            "/api/v1/comment/load",
            "/api/v1/comment_repay/load",
            "/api/v1/channel/channels"
    };

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        //1.获取request和response对象
        ServerHttpRequest request = exchange.getRequest();
        ServerHttpResponse response = exchange.getResponse();

        //2.游客接口直接放行；若恰好带了有效 token，仍然解析出用户，便于返回已赞/已收藏状态
        if (isAnonymous(request.getURI().getPath())) {
            return chain.filter(injectUserIfPresent(exchange));
        }

        //3.获取token
        String token = request.getHeaders().getFirst("token");

        //4.判断token是否存在
        if(StringUtils.isBlank(token)){
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return response.setComplete();
        }

        //5.判断token是否有效
        try {
            Claims claimsBody = AppJwtUtil.getClaimsBody(token);
            //是否是过期
            int result = AppJwtUtil.verifyToken(claimsBody);
            if(result == 1 || result  == 2){
                response.setStatusCode(HttpStatus.UNAUTHORIZED);
                return response.setComplete();
            }
            Object userId = claimsBody.get("id");
            if (userId == null) {
                response.setStatusCode(HttpStatus.UNAUTHORIZED);
                return response.setComplete();
            }

            // app 服务通过 userId 请求头建立当前用户上下文
            ServerHttpRequest authorizedRequest = request.mutate()
                    .headers(headers -> headers.set("userId", String.valueOf(userId)))
                    .build();
            return chain.filter(exchange.mutate().request(authorizedRequest).build());
        } catch (Exception e) {
            log.warn("无效的app登录令牌", e);
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return response.setComplete();
        }
    }

    /**
     * 判断是否属于游客可访问的只读接口
     */
    private boolean isAnonymous(String path) {
        for (String uri : ANONYMOUS_URIS) {
            if (path.contains(uri)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 游客接口的 token 是可选的：有且有效就注入 userId，没有或无效就当未登录继续放行，
     * 不能因为令牌过期把首页挡成 401。
     */
    private ServerWebExchange injectUserIfPresent(ServerWebExchange exchange) {
        String token = exchange.getRequest().getHeaders().getFirst("token");
        if (StringUtils.isBlank(token)) {
            return exchange;
        }
        try {
            Claims claimsBody = AppJwtUtil.getClaimsBody(token);
            int result = AppJwtUtil.verifyToken(claimsBody);
            if (result == 1 || result == 2) {
                return exchange;
            }
            Object userId = claimsBody.get("id");
            if (userId == null) {
                return exchange;
            }
            ServerHttpRequest authorizedRequest = exchange.getRequest().mutate()
                    .headers(headers -> headers.set("userId", String.valueOf(userId)))
                    .build();
            return exchange.mutate().request(authorizedRequest).build();
        } catch (Exception e) {
            log.debug("游客接口携带的app令牌无效，按未登录放行", e);
            return exchange;
        }
    }

    /**
     * 优先级设置  值越小  优先级越高
     * @return
     */
    @Override
    public int getOrder() {
        return 0;
    }
}
