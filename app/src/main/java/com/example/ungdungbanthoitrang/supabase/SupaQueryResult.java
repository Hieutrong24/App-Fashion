package com.example.ungdungbanthoitrang.supabase;
import java.util.*;
public final class SupaQueryResult implements Iterable<SupaDocument> {
    private final List<SupaDocument> docs;
    SupaQueryResult(List<SupaDocument> docs){this.docs=Collections.unmodifiableList(docs);}
    public List<SupaDocument> getDocuments(){return docs;}
    public int size(){return docs.size();}
    public boolean isEmpty(){return docs.isEmpty();}
    @Override public Iterator<SupaDocument> iterator(){return docs.iterator();}
}
