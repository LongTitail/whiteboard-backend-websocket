package longtitail.whiteboard.backend.websocket.config;

import org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TomcatWebSocketConfig implements WebServerFactoryCustomizer<TomcatServletWebServerFactory> {
	@Override
	public void customize(TomcatServletWebServerFactory factory) {
		// 自定义Tomcat配置
		factory.addConnectorCustomizers(connector -> {
			// 设置WebSocket文本缓冲区大小为64KB
			connector.setProperty("maxTextMessageBufferSize",
			                      "65536");
			connector.setProperty("maxBinaryMessageBufferSize",
			                      "65536");
		});
	}
}
