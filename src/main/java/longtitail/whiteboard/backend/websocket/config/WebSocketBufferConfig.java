package longtitail.whiteboard.backend.websocket.config;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;

@SpringBootConfiguration
public class WebSocketBufferConfig {
	@Bean
	public WebServerFactoryCustomizer<TomcatServletWebServerFactory> customizeWebSocketBufferSize() {
		return factory -> factory.addConnectorCustomizers(connector -> {
			//设置WebSocket文本缓冲区大小为64KB(65536字节)
			connector.setProperty("maxTextMessageBufferSize",
			                      "65536");
			connector.setProperty("maxBinaryMessageBufferSize",
			                      "65536");

			System.out.println("WebSocket 缓冲区大小已设置为: " + connector.getProperty("maxTextMessageBufferSize"));
		});
	}
}
