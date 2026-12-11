package com.campus.client.controller;

import com.campus.client.model.*;
import com.campus.client.service.GroupDiscussionService;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class GroupDiscussionController {
    private final GroupDiscussionService service;
    public GroupDiscussionController(GroupDiscussionService service) {
        if(service==null) throw new IllegalArgumentException("GroupDiscussionService is required.");
        this.service=service;
    }
    public CompletableFuture<List<GroupConversationSummary>> getMyGroups(){return service.getMyGroups();}
    public CompletableFuture<List<GroupConversationSummary>> discover(){return service.getDiscoverableGroups();}
    public CompletableFuture<List<GroupMessage>> messages(long id,int limit,int offset){return service.getMessages(id,limit,offset);}
    public CompletableFuture<GroupMessage> send(long id,String content){return service.sendMessage(id,content);}
    public CompletableFuture<Boolean> markRead(long id){return service.markRead(id);}
    public CompletableFuture<Boolean> create(String n,String d,String v){return service.createGroup(n,d,v);}
    public CompletableFuture<Boolean> join(long id){return service.joinPublic(id);}
    public CompletableFuture<Boolean> requestJoin(long id){return service.requestJoin(id);}
    public CompletableFuture<List<GroupMember>> members(long id){return service.getMembers(id);}
    public CompletableFuture<List<GroupMember>> pending(long id){return service.getPending(id);}
    public CompletableFuture<Boolean> approve(long id){return service.approve(id);}
    public CompletableFuture<Boolean> reject(long id){return service.reject(id);}
    public CompletableFuture<Boolean> remove(long id){return service.remove(id);}
    public CompletableFuture<Boolean> updateRole(long id,String role){return service.updateRole(id,role);}
    public CompletableFuture<Boolean> leave(long id){return service.leave(id);}
}
