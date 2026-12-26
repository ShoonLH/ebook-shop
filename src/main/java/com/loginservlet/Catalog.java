package com.loginservlet;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
public final class Catalog {
    public static final class Book {
        private final String id,category,title; private final int price;
        Book(String id,String category,String title,int price){this.id=id;this.category=category;this.title=title;this.price=price;}
        public String getId(){return id;} public String getCategory(){return category;} public String getTitle(){return title;}
        public int getPrice(){return price;} public boolean isOrderable(){return price>=0;}
    }
    private final Map<String,Book> books=new LinkedHashMap<>();
    Catalog() throws IOException {
        try(InputStream in=Catalog.class.getResourceAsStream("/catalog.tsv")){
            if(in==null) throw new IOException("Missing catalog");
            try(BufferedReader reader=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8))){
                for(String line;(line=reader.readLine())!=null;){String[] item=line.split("\t",-1);books.put(item[0],new Book(item[0],item[1],item[2],Integer.parseInt(item[3])));}
            }
        }
    }
    Book find(String id){return books.get(id);}
    List<Book> list(String category){return books.values().stream().filter(b->category==null||category.isBlank()||b.getCategory().equals(category)).toList();}
    List<String> categories(){return books.values().stream().map(Book::getCategory).distinct().toList();}
}
