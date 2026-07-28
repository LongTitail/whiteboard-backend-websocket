package longtitail.whiteboard.backend.websocket.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.server.standard.ServerEndpointExporter;

@Configuration
public class WebSocketConfig {

	/**
	 * 注入ServerEndpointExporter
	 * 这个bean会自动注册使用了@ServerEndpoint注解的类
	 * 如果不注入这个bean，@ServerEndpoint注解将不会生效，导致 404
	 */
	@Bean
	public ServerEndpointExporter serverEndpointExporter() {
		return new ServerEndpointExporter();
	}
}
