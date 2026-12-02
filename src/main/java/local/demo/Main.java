package local.demo;

import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.regex.*;

public class Main {
    private static final int PORT = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
    private static final String DB = "student_management_db";
    private static final String URL = System.getenv().getOrDefault("DB_URL", "jdbc:mysql://localhost:3306/" + DB + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
    private static final String USER = System.getenv().getOrDefault("DB_USER", "root");
    private static final String PASS = System.getenv().getOrDefault("DB_PASSWORD", "");
    record Item(long id, String full_name, String email, String course, String phone) {}
    public static void main(String[] args) throws Exception {
        Class.forName("com.mysql.cj.jdbc.Driver");
        try (Connection c = connection(); Statement s = c.createStatement()) {
            s.executeUpdate("CREATE TABLE IF NOT EXISTS records (id BIGINT PRIMARY KEY AUTO_INCREMENT, full_name VARCHAR(120) NOT NULL, email VARCHAR(180) NOT NULL UNIQUE, course VARCHAR(120) NOT NULL, phone VARCHAR(40) NULL, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        }
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.createContext("/api/records", Main::api); server.createContext("/", Main::staticFiles);
        server.setExecutor(java.util.concurrent.Executors.newFixedThreadPool(8)); server.start();
        System.out.println("CampusDesk running at http://localhost:" + PORT);
    }
    private static Connection connection() throws SQLException { return DriverManager.getConnection(URL, USER, PASS); }
    private static void api(HttpExchange x) throws IOException {
        try { String method=x.getRequestMethod(), path=x.getRequestURI().getPath();
            if (method.equals("GET") && path.equals("/api/records")) { send(x,200,jsonList()); return; }
            if (method.equals("POST") && path.equals("/api/records")) { Map<String,String> b=parse(read(x)); Item item=from(b); save(item); send(x,201,"{\"ok\":true}"); return; }
            if (method.equals("DELETE") && path.matches("/api/records/[0-9]+")) { long id=Long.parseLong(path.substring(path.lastIndexOf('/')+1)); try(Connection c=connection();PreparedStatement p=c.prepareStatement("DELETE FROM records WHERE id=?")){p.setLong(1,id);p.executeUpdate();} send(x,200,"{\"ok\":true}");return;}
            send(x,404,"{\"error\":\"Not found\"}");
        } catch(IllegalArgumentException e){send(x,400,"{\"error\":"+quote(e.getMessage())+"}");} catch(Exception e){e.printStackTrace();send(x,500,"{\"error\":\"Database error. Check XAMPP MySQL and setup instructions.\"}");}
    }
    private static Item from(Map<String,String> body) {
            String full_name = Objects.toString(body.get("full_name"), "").trim();
            String email = Objects.toString(body.get("email"), "").trim();
            String course = Objects.toString(body.get("course"), "").trim();
            String phone = Objects.toString(body.get("phone"), "").trim();
            if (full_name.isEmpty()) throw new IllegalArgumentException("Full name is required");
            if (email.isEmpty()) throw new IllegalArgumentException("Email is required");
            if (course.isEmpty()) throw new IllegalArgumentException("Course is required");
        return new Item(0, full_name, email, course, phone);
    }
    private static void save(Item item) throws SQLException { String sql="INSERT INTO records (full_name, email, course, phone) VALUES (?, ?, ?, ?)"; try(Connection c=connection();PreparedStatement ps=c.prepareStatement(sql)){
                ps.setString(1, item.full_name());
                ps.setString(2, item.email());
                ps.setString(3, item.course());
                ps.setString(4, item.phone());
            ps.executeUpdate(); } }
    private static String jsonList() throws SQLException { StringBuilder out=new StringBuilder("["); try(Connection c=connection();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT * FROM records ORDER BY id DESC")){boolean first=true;while(r.next()){if(!first)out.append(',');first=false;out.append("{\"id\":").append(r.getLong("id"));
                out.append(",\"full_name\":").append(quote(r.getString("full_name")));
                out.append(",\"email\":").append(quote(r.getString("email")));
                out.append(",\"course\":").append(quote(r.getString("course")));
                out.append(",\"phone\":").append(quote(r.getString("phone")));
                out.append('}');}} return out.append(']').toString(); }
    private static String quote(String v) { if(v==null)return "null"; return "\""+v.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r")+"\""; }
    private static Map<String, String> parse(String text) {
        Map<String, String> values = new HashMap<>();
        Pattern pattern = Pattern.compile(
                "\"([^\"]+)\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\""
        );
        Matcher matcher = pattern.matcher(text);

        while (matcher.find()) {
            String value = matcher.group(2)
                    .replace("\\\"", "\"")
                    .replace("\\n", "\n")
                    .replace("\\r", "\r")
                    .replace("\\\\", "\\");
            values.put(matcher.group(1), value);
        }
        return values;
    }
    private static String read(HttpExchange x)throws IOException{return new String(x.getRequestBody().readAllBytes(),StandardCharsets.UTF_8);}
    private static void send(HttpExchange x,int status,String body)throws IOException{byte[] b=body.getBytes(StandardCharsets.UTF_8);x.getResponseHeaders().set("Content-Type","application/json; charset=utf-8");x.getResponseHeaders().set("Access-Control-Allow-Origin","*");x.sendResponseHeaders(status,b.length);try(OutputStream o=x.getResponseBody()){o.write(b);}}
    private static void staticFiles(HttpExchange x)throws IOException{String path=x.getRequestURI().getPath();if(path.equals("/"))path="/index.html";if(path.contains("..")){x.sendResponseHeaders(400,-1);return;}Path file=Path.of("src/main/resources/web"+path).normalize();if(!file.startsWith(Path.of("src/main/resources/web"))||!Files.isRegularFile(file)){x.sendResponseHeaders(404,-1);return;}String type=path.endsWith(".css")?"text/css":path.endsWith(".js")?"application/javascript":"text/html";byte[] b=Files.readAllBytes(file);x.getResponseHeaders().set("Content-Type",type+"; charset=utf-8");x.sendResponseHeaders(200,b.length);try(OutputStream o=x.getResponseBody()){o.write(b);}}
}
