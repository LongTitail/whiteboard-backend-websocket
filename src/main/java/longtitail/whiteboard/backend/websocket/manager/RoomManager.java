package longtitail.whiteboard.backend.websocket.manager;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.websocket.Session;
import longtitail.whiteboard.backend.websocket.data.Member;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

public class RoomManager {
	//存储所有房间，key是房间id，value是该房间内的所有session
	private static final Map<Integer, CopyOnWriteArraySet<Session>> rooms = new ConcurrentHashMap<>();

	//存储房间成员信息，key是房间id，value是成员列表
	private static final Map<Integer, List<Member>> memberInfo = new ConcurrentHashMap<>();

	//Jackson ObjectMapper用于JSON序列化
	private static final ObjectMapper objectMapper = new ObjectMapper();

	/**
	 * 将用户加入指定房间
	 * @param roomId 房间ID
	 * @param session 用户session
	 */
	public static void addUserToRoom(Integer roomId,
	                                 Session session) {
		rooms.computeIfAbsent(roomId,
		                      k -> new CopyOnWriteArraySet<>())
				.add(session);
		Map<String, Object> userProperties = session.getUserProperties();
		Integer userId = (Integer) userProperties.get("userId");
		String username = (String) userProperties.get("username");
		Boolean isAdmin = (Boolean) userProperties.get("isAdmin");
		Member member = new Member(userId,
		                           username,
		                           isAdmin);
		memberInfo.computeIfAbsent(roomId,
		                           k -> new ArrayList<>())
				.add(member);
		// 广播成员消息
		broadcastMemberMessage(roomId);
	}

	/**
	 * 从房间中移除用户
	 * @param roomId 房间ID
	 * @param session 用户session
	 */
	public static void removeUserFromRoom(Integer roomId,
	                                      Session session) {
		CopyOnWriteArraySet<Session> room = rooms.get(roomId);
		List<Member> members = memberInfo.get(roomId);
		if (room != null && members != null) {
			room.remove(session);
			ListIterator<Member> iterator = members.listIterator();
			while (iterator.hasNext()) {
				Member member = iterator.next();
				if (Objects.equals(member.getUserId(),
				                   (Integer) session.getUserProperties()
						                   .get("userId"))) {
					iterator.remove();
					break;
				}
			}
			//如果房间为空，删除房间
			if (room.isEmpty() && members.isEmpty()) {
				rooms.remove(roomId);
				memberInfo.remove(roomId);
			} else {
				broadcastMemberMessage(roomId);
			}
		}
	}

	/**
	 * 向房间内广播消息
	 * @param session 发送者session
	 * @param message 消息内容
	 * @param type 消息类型（"fabric", "chat", "member"）
	 */
	public static void broadcastToRoom(Session session,
	                                   String message,
	                                   String type) {
		Integer roomId = getRoomIdFromSession(session);
		if (roomId == null) {
			System.err.println("无法获取房间ID，session可能已失效");
			return;
		}

		CopyOnWriteArraySet<Session> room = rooms.get(roomId);
		if (room == null) {
			return;
		}

		//向房间内的session逐个发送消息
		for (Session s : room) {
			//非chat消息,跳过自己
			if (! type.equals("chat") && s == session) {
				continue;
			}

			if (s != null && s.isOpen()) {
				try {
					//双重检查，防止发送瞬间连接断开
					if (s.getBasicRemote() != null) {
						//发送消息
						s.getBasicRemote()
								.sendText(message);
					}
				} catch (IllegalStateException e) {
					//连接正在关闭或已关闭
					System.err.println("发送失败，连接状态异常: " + e.getMessage());
					removeUserFromRoom(roomId,
					                   s); //清理坏连接
				} catch (IOException e) {
					e.printStackTrace();
					removeUserFromRoom(roomId,
					                   s); //清理坏连接
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
		}
	}

	/**
	 * 广播成员消息
	 */
	public static void broadcastMemberMessage(Integer roomId) {
		List<Member> members = getMembersInRoom(roomId);
		if (members == null || members.isEmpty()) {
			return;
		}

		Map<String, Object> msg = new HashMap<>();
		msg.put("type",
		        "member");
		msg.put("data",
		        members);

		try {
			String message = objectMapper.writeValueAsString(msg);
			//广播给房间内所有用户
			CopyOnWriteArraySet<Session> room = rooms.get(roomId);
			if (room != null) {
				for (Session s : room) {
					if (s != null && s.isOpen()) {
						try {
							s.getBasicRemote()
									.sendText(message);
						} catch (Exception e) {
							System.err.println("发送成员消息失败: " + e.getMessage());
						}
					}
				}
			}
		} catch (JsonProcessingException e) {
			System.err.println("序列化成员消息失败: " + e.getMessage());
		}
	}

	/**
	 * 获取房间内的成员列表
	 * @return 成员列表
	 */
	private static List<Member> getMembersInRoom(Integer roomId) {
		return memberInfo.get(roomId);
	}

	/**
	 * 从Session的attributes中获取房间ID
	 * @return 房间ID，如果找不到则返回null
	 */
	private static Integer getRoomIdFromSession(Session session) {
		// 使用 getAttributes() 获取属性map
		Object roomIdObj = session.getUserProperties()
				.get("roomId");
		if (roomIdObj instanceof Integer) {
			return (Integer) roomIdObj;
		}
		return null;
	}
}
