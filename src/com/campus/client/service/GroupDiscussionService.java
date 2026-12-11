package com.campus.client.service;

import com.campus.client.core.AppContext;
import com.campus.client.model.GroupConversationSummary;
import com.campus.client.model.GroupMember;
import com.campus.client.model.GroupMessage;
import com.campus.client.network.CampusServerConnection;
import com.campus.client.protocol.NetworkResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Client API for group discovery, membership moderation and discussions. */
public final class GroupDiscussionService {
    private final CampusServerConnection connection;
    private final AppContext context;
    private final ObjectMapper mapper;

    public GroupDiscussionService(CampusServerConnection connection,
                                  AppContext context, ObjectMapper mapper) {
        if (connection == null || context == null || mapper == null)
            throw new IllegalArgumentException("Group discussion dependencies are required.");
        this.connection = connection;
        this.context = context;
        this.mapper = mapper;
    }

    public CompletableFuture<List<GroupConversationSummary>> getMyGroups() {
        requireAvailable();
        return connection.sendRequest("GROUP_MY_GROUPS", mapper.createObjectNode())
                .thenApply(r -> parseSummaries(requireArray(r)));
    }

    public CompletableFuture<List<GroupConversationSummary>> getDiscoverableGroups() {
        requireAvailable();
        return connection.sendRequest("GROUP_LIST", mapper.createObjectNode())
                .thenApply(r -> {
                    List<GroupConversationSummary> groups = new ArrayList<>();
                    for (JsonNode n : requireArray(r)) {
                        groups.add(new GroupConversationSummary(longValue(n,"groupId"),
                                longValue(n,"createdByUserId"), text(n,"groupName"),
                                optional(n,"description"), text(n,"visibility"),
                                optional(n,"createdAt"), "NOT_MEMBER", null, 0));
                    }
                    return List.copyOf(groups);
                });
    }

    public CompletableFuture<List<GroupMessage>> getMessages(long groupId, int limit, int offset) {
        requireAvailable();
        ObjectNode p=mapper.createObjectNode().put("groupId",groupId).put("limit",limit).put("offset",offset);
        return connection.sendRequest("GROUP_MESSAGES",p).thenApply(r -> {
            List<GroupMessage> result=new ArrayList<>();
            for(JsonNode n:requireArray(r)) result.add(parseMessage(n));
            return List.copyOf(result);
        });
    }

    public CompletableFuture<GroupMessage> sendMessage(long groupId,String content) {
        requireAvailable();
        if(content==null || content.isBlank() || content.trim().length()>5000)
            return CompletableFuture.failedFuture(new IllegalArgumentException("Messages must contain 1 to 5000 characters."));
        ObjectNode p=mapper.createObjectNode().put("groupId",groupId).put("content",content.trim());
        return connection.sendRequest("GROUP_SEND_MESSAGE",p)
                .thenApply(r -> parseMessage(ServerResponseSupport.requireData(r)));
    }

    public CompletableFuture<Boolean> markRead(long groupId) {
        return action("GROUP_MARK_READ", mapper.createObjectNode().put("groupId",groupId));
    }
    public CompletableFuture<Boolean> createGroup(String name,String description,String visibility) {
        ObjectNode p=mapper.createObjectNode().put("name",name).put("description",description).put("visibility",visibility);
        return action("GROUP_CREATE",p);
    }
    public CompletableFuture<Boolean> joinPublic(long groupId) {
        return action("GROUP_JOIN_PUBLIC",mapper.createObjectNode().put("groupId",groupId));
    }
    public CompletableFuture<Boolean> requestJoin(long groupId) {
        return action("GROUP_REQUEST_JOIN",mapper.createObjectNode().put("groupId",groupId));
    }
    public CompletableFuture<List<GroupMember>> getMembers(long groupId) {
        return arrayAction("GROUP_MEMBERS",groupId);
    }
    public CompletableFuture<List<GroupMember>> getPending(long groupId) {
        return arrayAction("GROUP_PENDING_REQUESTS",groupId);
    }
    public CompletableFuture<Boolean> approve(long membershipId) {
        return action("GROUP_APPROVE_REQUEST",mapper.createObjectNode().put("membershipId",membershipId));
    }
    public CompletableFuture<Boolean> reject(long membershipId) {
        return action("GROUP_REJECT_REQUEST",mapper.createObjectNode().put("membershipId",membershipId));
    }
    public CompletableFuture<Boolean> remove(long membershipId) {
        return action("GROUP_REMOVE_MEMBER",mapper.createObjectNode().put("membershipId",membershipId));
    }
    public CompletableFuture<Boolean> updateRole(long membershipId,String role) {
        return action("GROUP_UPDATE_MEMBER_ROLE",mapper.createObjectNode().put("membershipId",membershipId).put("role",role));
    }
    public CompletableFuture<Boolean> leave(long groupId) {
        return action("GROUP_LEAVE",mapper.createObjectNode().put("groupId",groupId));
    }

    private CompletableFuture<Boolean> action(String action,ObjectNode payload) {
        requireAvailable();
        return connection.sendRequest(action,payload).thenApply(r ->
                ServerResponseSupport.requireData(r).path("updated").asBoolean(true));
    }
    private CompletableFuture<List<GroupMember>> arrayAction(String action,long groupId) {
        requireAvailable();
        return connection.sendRequest(action,mapper.createObjectNode().put("groupId",groupId))
                .thenApply(r -> {
                    List<GroupMember> result=new ArrayList<>();
                    for(JsonNode n:requireArray(r)) result.add(new GroupMember(
                            longValue(n,"membershipId"),longValue(n,"userId"),
                            optional(n,"fullName"),text(n,"username"),optional(n,"accountRole"),
                            longValue(n,"groupId"),text(n,"membershipRole"),text(n,"status")));
                    return List.copyOf(result);
                });
    }
    private List<GroupConversationSummary> parseSummaries(JsonNode array) {
        List<GroupConversationSummary> result=new ArrayList<>();
        for(JsonNode n:array) {
            JsonNode g=n.path("group");
            JsonNode last=n.path("lastMessage");
            result.add(new GroupConversationSummary(longValue(g,"groupId"),
                    longValue(g,"createdByUserId"),text(g,"groupName"),optional(g,"description"),
                    text(g,"visibility"),optional(g,"createdAt"),text(n,"membershipRole"),
                    last.isObject()?parseMessage(last):null,longValue(n,"unreadCount")));
        }
        return List.copyOf(result);
    }
    private GroupMessage parseMessage(JsonNode n) {
        return new GroupMessage(longValue(n,"groupMessageId"),longValue(n,"groupId"),
                longValue(n,"senderId"),text(n,"content"),text(n,"sentAt"));
    }
    private JsonNode requireArray(NetworkResponse r) {
        JsonNode d=ServerResponseSupport.requireData(r);
        if(!d.isArray()) throw new IllegalStateException("CampusServer returned an invalid group list.");
        return d;
    }
    private static long longValue(JsonNode n,String f) {
        JsonNode v=n.get(f);
        if(v==null || !v.canConvertToLong() || v.asLong()<0)
            throw new IllegalStateException("CampusServer returned invalid "+f+".");
        return v.asLong();
    }
    private static String text(JsonNode n,String f) {
        String v=optional(n,f);
        if(v==null || v.isBlank()) throw new IllegalStateException("CampusServer returned invalid "+f+".");
        return v;
    }
    private static String optional(JsonNode n,String f) {
        JsonNode v=n.get(f); return v==null || v.isNull()?"":v.asText("");
    }
    private void requireAvailable() {
        if(!context.getClientSession().isAuthenticated())
            throw new IllegalStateException("Authentication is required for group discussions.");
        if(!connection.isConnected())
            throw new IllegalStateException("CampusServer connection is unavailable.");
    }
}
