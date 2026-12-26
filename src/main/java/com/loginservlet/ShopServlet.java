package com.loginservlet;
import javax.servlet.*;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.sql.*;
import java.security.GeneralSecurityException;
import java.util.*;

@WebServlet(urlPatterns={"/shop","/book","/register","/login","/logout","/order","/orders"})
public class ShopServlet extends HttpServlet {
    private Catalog catalog;
    @Override public void init() throws ServletException {
        try {catalog=new Catalog();}catch(IOException e){throw new ServletException(e);}
    }
    private String value(HttpServletRequest r,String k){String v=r.getParameter(k);return v==null?"":v.trim();}
    private Integer user(HttpServletRequest r){HttpSession s=r.getSession(false);return s==null?null:(Integer)s.getAttribute("customerId");}
    private String csrf(HttpServletRequest r){HttpSession s=r.getSession();if(s.getAttribute("csrf")==null)s.setAttribute("csrf",UUID.randomUUID().toString());return (String)s.getAttribute("csrf");}
    private void render(HttpServletRequest r,HttpServletResponse s,String page,int status,String message) throws ServletException,IOException{
        s.setStatus(status);r.setAttribute("page",page);r.setAttribute("message",message);r.setAttribute("token",csrf(r));r.setAttribute("categories",catalog.categories());
        r.getRequestDispatcher("/WEB-INF/views/shop.jsp").forward(r,s);
    }
    private void redirect(HttpServletRequest r,HttpServletResponse s,String path)throws IOException{s.sendRedirect(r.getContextPath()+path);}
    @Override protected void doGet(HttpServletRequest r,HttpServletResponse s)throws ServletException,IOException{
        try {
            switch(r.getServletPath()){
                case "/shop":r.setAttribute("books",catalog.list(r.getParameter("category")));render(r,s,"catalog",200,"");break;
                case "/book":{
                    Catalog.Book book=catalog.find(value(r,"id"));if(book==null){s.sendError(404);return;}
                    r.setAttribute("book",book);render(r,s,"book",200,"");break;}
                case "/register":render(r,s,"register",200,"");break;
                case "/login":render(r,s,"login",200,"");break;
                case "/order":{
                    if(user(r)==null){redirect(r,s,"/login");return;}
                    Catalog.Book book=catalog.find(value(r,"book"));if(book==null||!book.isOrderable()){s.sendError(404);return;}
                    r.setAttribute("book",book);render(r,s,"order",200,"");break;}
                case "/orders":{
                    if(user(r)==null){redirect(r,s,"/login");return;}
                    List<Map<String,Object>> orders=new ArrayList<>();
                    try(Connection c=DatabaseConnection.open();PreparedStatement q=c.prepareStatement("SELECT id,book_title,price_mmk,recipient_name,city FROM orders WHERE customer_id=? ORDER BY id DESC")){
                        q.setInt(1,user(r));try(ResultSet rows=q.executeQuery()){while(rows.next())orders.add(Map.of("id",rows.getInt(1),"title",rows.getString(2),"price",rows.getInt(3),"recipient",rows.getString(4),"city",rows.getString(5)));}
                    }
                    r.setAttribute("orders",orders);
                    boolean created=orders.stream().anyMatch(o->o.get("id").toString().equals(r.getParameter("created")));
                    render(r,s,"orders",200,created?"Order confirmed":"");break;}
                default:s.sendError(404);
            }
        }catch(SQLException e){render(r,s,"login",503,"Database unavailable. Configure the local demo database.");}
    }
    @Override protected void doPost(HttpServletRequest r,HttpServletResponse s)throws ServletException,IOException{
        r.setCharacterEncoding("UTF-8");
        if(!csrf(r).equals(value(r,"csrf"))){s.sendError(403);return;}
        try{
            switch(r.getServletPath()){
                case "/register":register(r,s);break;
                case "/login":login(r,s);break;
                case "/logout":r.getSession().invalidate();redirect(r,s,"/shop");break;
                case "/order":order(r,s);break;
                default:s.sendError(405);
            }
        }catch(SQLException|GeneralSecurityException e){render(r,s,"login",503,"Database or account setup unavailable.");}
    }
    private void register(HttpServletRequest r,HttpServletResponse s)throws SQLException,GeneralSecurityException,ServletException,IOException{
        String name=value(r,"name"),email=value(r,"email"),password=value(r,"pass"),contact=value(r,"contact");
        if(!password.equals(value(r,"re_pass"))){render(r,s,"register",400,"Passwords do not match");return;}
        if(name.isBlank()||name.length()>100||!email.contains("@")||email.length()>254||password.length()<8||password.length()>100||contact.length()>20){
            render(r,s,"register",400,"Enter valid account details and a password of at least 8 characters.");return;}
        try(Connection c=DatabaseConnection.open();PreparedStatement q=c.prepareStatement("INSERT INTO login(name,email,password_hash,contact) VALUES(?,?,?,?)")){
            q.setString(1,name);q.setString(2,email);q.setString(3,HashPassword.hash(password));q.setString(4,contact);q.executeUpdate();
        }catch(SQLIntegrityConstraintViolationException e){render(r,s,"register",409,"Username already exists");return;}
        render(r,s,"login",200,"Registration successful");
    }
    private void login(HttpServletRequest r,HttpServletResponse s)throws SQLException,GeneralSecurityException,ServletException,IOException{
        try(Connection c=DatabaseConnection.open();PreparedStatement q=c.prepareStatement("SELECT id,name,password_hash FROM login WHERE name=?")){
            q.setString(1,value(r,"name"));
            try(ResultSet rows=q.executeQuery()){
                if(rows.next()&&HashPassword.verify(value(r,"pass"),rows.getString("password_hash"))){
                    r.changeSessionId();r.getSession().setAttribute("customerId",rows.getInt("id"));r.getSession().setAttribute("customerName",rows.getString("name"));
                    redirect(r,s,"/shop");return;
                }
            }
        }
        render(r,s,"login",401,"Invalid username or password");
    }
    private void order(HttpServletRequest r,HttpServletResponse s)throws SQLException,ServletException,IOException{
        Integer id=user(r);if(id==null){redirect(r,s,"/login");return;}
        Catalog.Book book=catalog.find(value(r,"book"));
        if(book==null||!book.isOrderable()){s.sendError(400);return;}
        r.setAttribute("book",book);
        String recipient=value(r,"recipient"),email=value(r,"email"),address=value(r,"address"),city=value(r,"city");
        if(recipient.isBlank()||recipient.length()>100||!email.contains("@")||email.length()>254||address.isBlank()||address.length()>255||city.isBlank()||city.length()>100){
            render(r,s,"order",400,"Delivery details are required");return;
        }
        try(Connection c=DatabaseConnection.open();PreparedStatement q=c.prepareStatement("INSERT INTO orders(customer_id,book_key,book_title,price_mmk,recipient_name,recipient_email,address,city) VALUES(?,?,?,?,?,?,?,?)",Statement.RETURN_GENERATED_KEYS)){
            q.setInt(1,id);q.setString(2,book.getId());q.setString(3,book.getTitle());q.setInt(4,book.getPrice());q.setString(5,recipient);q.setString(6,email);q.setString(7,address);q.setString(8,city);q.executeUpdate();
            try(ResultSet ids=q.getGeneratedKeys()){if(!ids.next())throw new SQLException("Missing order reference");redirect(r,s,"/orders?created="+ids.getInt(1));}
        }
    }
}
