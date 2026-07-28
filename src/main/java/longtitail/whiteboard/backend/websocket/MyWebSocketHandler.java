package longtitail.whiteboard.backend.websocket;

import com.alibaba.fastjson.JSONObject;
import jakarta.websocket.CloseReason;
import jakarta.websocket.EndpointConfig;
import jakarta.websocket.OnClose;
import jakarta.websocket.OnMessage;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;
import longtitail.whiteboard.backend.websocket.common.result.StandardResult;
import longtitail.whiteboard.backend.websocket.data.Member;
import longtitail.whiteboard.backend.websocket.manager.RoomManager;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * 主服务程序
 */
@ServerEndpoint(value = "/ws/whiteboard/{room_id}")
@Component
public class MyWebSocketHandler extends TextWebSocketHandler {
	/**
	 * 有新连接，向HTTP服务器验证用户是否属于这个房间，并保存用户信息，然后把用户加入房间
	 */
	@OnOpen
	public void onOpen(Session session,
	                   @PathParam("room_id") Integer roomId,
	                   EndpointConfig config) {
		//websocket协议没有请求头,token只能放在url查询参数,/ws/whiteboard/{roomId}?token=
		//从session的request中获取查询参数
		Map<String, List<String>> params = session.getRequestParameterMap();

		//获取token参数
		List<String> tokenList = params.get("token");
		String token = tokenList != null && ! tokenList.isEmpty() ? tokenList.getFirst() : null;

		if (token == null) {
			//没有token，关闭连接
			try {
				session.close(new CloseReason(CloseReason.CloseCodes.CANNOT_ACCEPT,
				                              "缺少令牌"));
			} catch (IOException e) {
				e.printStackTrace();
			}
			return;
		}

		//验证token有效性以及用户是否属于这个房间
		//用webclient向http服务器发请求
		WebClient webClient = WebClient.create("http://localhost:8080");
		Mono<StandardResult<Member>> responseMono = webClient.get()
				.uri("/api/room/{room_id}".replace("{room_id}",
				                                   roomId.toString()))
				.header("Authorization",
				        "Bearer " + token)
				.accept(MediaType.APPLICATION_JSON)
				.retrieve()
				.bodyToMono(new ParameterizedTypeReference<StandardResult<Member>>() {
				});

		StandardResult<Member> result;
		try {
			//block()会阻塞，直到HTTP请求完成并返回结果
			result = responseMono.block();
		} catch (Exception e) {
			//处理网络异常或其他非200状态码
			try {
				session.close(new CloseReason(CloseReason.CloseCodes.CANNOT_ACCEPT,
				                              "验证服务异常"));
			} catch (IOException ex) {
				ex.printStackTrace();
			}
			return;
		}

		//根据result判断验证结果
		if (result != null && (result.getCode() == 200)) {
			// 验证成功后，将roomId,userInfo存入 session 的 attributes 中
			Map<String, Object> userProperties = session.getUserProperties();
			userProperties.put("roomId",
			                   roomId);
			Member data = result.getData();
			Integer userId = data.getUserId();
			String username = data.getUsername();
			Boolean isAdmin = data.getIsAdmin();
			userProperties.put("userId",
			                   userId);
			userProperties.put("username",
			                   username);
			userProperties.put("isAdmin",
			                   isAdmin);
			//将session存入房间
			RoomManager.addUserToRoom(roomId,
			                          session);
		} else {
			//验证失败，关闭连接
			String errorMsg = result != null ? result.getMsg() : "未知错误";
			System.out.println("验证失败: " + errorMsg);
			try {
				session.close(new CloseReason(CloseReason.CloseCodes.CANNOT_ACCEPT,
				                              "加入房间失败: " + errorMsg));
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
	}

	/**
	 * 接收到客户端消息时，广播到全房间
	 */
	@OnMessage
	public void onMessage(String message,
	                      Session session) {
		System.out.println("=== 收到原始消息，长度: " + message.length() + " ===");
		try {
			//只解析第一层，不直接解析整个对象
			JSONObject json = JSONObject.parseObject(message);
			String type = json.getString("type");

			System.out.println("收到消息类型: " + type);

			if ("fabric".equals(type)) {
				RoomManager.broadcastToRoom(session,
				                            message,
				                            "fabric");
			} else if ("chat".equals(type)) {
				RoomManager.broadcastToRoom(session,
				                            message,
				                            "chat");
			} else if ("member".equals(type)) {
				RoomManager.broadcastMemberMessage((Integer) session.getUserProperties()
						.get("roomId"));
			}
		} catch (Exception e) {
			e.printStackTrace();
			System.err.println("消息处理异常: " + e.getMessage());
		}
	}

	/**
	 * 断连时把用户移出房间
	 */
	@OnClose
	public void onClose(Session session,
	                    @PathParam("room_id") Integer roomId) {
		RoomManager.removeUserFromRoom(roomId,
		                               session);
	}
}
