package org.example;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import jakarta.servlet.http.*;
import org.example.models.*;
import org.example.singleton.DatabaseManager;
import org.example.facade.ReservationFacade;
import org.example.factory.ResourceFactory.*;
import org.example.factory.ResourceFactory;
import java.time.*;
import java.util.*;
import java.sql.*;

@RestController
@RequestMapping("/api")
public class CampusController {
    private final DatabaseManager db = DatabaseManager.getInstance();
    private final ReservationFacade facade = new ReservationFacade();
    private User user(HttpSession s) throws SQLException {
        Integer id = (Integer)s.getAttribute("userId");
        User u = id == null ? null : db.getUserById(id);
        if(u == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return u;
    }
    private boolean admin(User u){return u.getRole().equalsIgnoreCase("Admin");}
    private User requireAdmin(HttpSession s) throws SQLException {
        User u=user(s); if(!admin(u)) throw new ResponseStatusException(HttpStatus.FORBIDDEN); return u;
    }
    @PostMapping("/login") public User login(@RequestParam int userId,@RequestParam String password,HttpServletRequest req) throws SQLException {
        User u=db.login(userId,password);
        if(u==null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        req.getSession().invalidate(); req.getSession().setAttribute("userId",u.getId()); return u;
    }
    @GetMapping("/me") public User me(HttpSession s) throws SQLException {return user(s);}
    @PostMapping("/logout") public void logout(HttpSession s){s.invalidate();}
    @GetMapping("/resources") public List<Resource> resources(HttpSession s) throws SQLException {user(s);return db.getResources();}
    @GetMapping("/users") public List<User> users(HttpSession s) throws SQLException {requireAdmin(s);return db.getUsers();}
    @GetMapping("/reservations") public List<Reservation> reservations(HttpSession s) throws SQLException {
        User u=user(s);return db.getReservations().stream().filter(r->admin(u)||r.getUser().getId()==u.getId()).toList();
    }
    @PostMapping({"/book","/calendar/import"}) public synchronized String book(@RequestParam int resourceId,@RequestParam String start,@RequestParam String end,HttpSession s) throws SQLException {
        User u=user(s); Resource r=db.getResourceById(resourceId);
        if(r==null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        LocalDateTime a=LocalDateTime.parse(start), b=LocalDateTime.parse(end);
        if(a.isBefore(LocalDateTime.now())||!b.isAfter(a)) return "Rejected";
        int id=db.getReservations().stream().mapToInt(Reservation::getId).max().orElse(0)+1;
        Reservation reservation=new Reservation(id,u,r,a,b);facade.bookReservation(reservation);return reservation.getStatus();
    }
    @PostMapping("/reservation/{id}/{action}") public synchronized String action(@PathVariable int id,@PathVariable String action,HttpSession s) throws SQLException {
        User u=user(s);Reservation r=db.getReservationById(id);
        if(r==null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if(!admin(u)&&r.getUser().getId()!=u.getId()) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        switch(action){
            case "cancel" -> facade.cancelReservation(id,u);
            case "checkin" -> facade.checkIn(id,u);
            case "approve" -> facade.approveReservation(id,requireAdmin(s));
            case "reject" -> {facade.rejectReservation(id,requireAdmin(s)); if(r.getStatus().equals("Pending")) facade.notifyWaitlist(r.getResource());}
            case "noshow" -> facade.markNoShow(id,requireAdmin(s));
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return db.getReservationById(id).getStatus();
    }
    @PostMapping("/waitlist") public String join(@RequestParam int resourceId,HttpSession s) throws SQLException {
        User u=user(s);Resource r=db.getResourceById(resourceId);if(r==null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if(r instanceof Lab&&!u.isTrained()) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        facade.joinWaitlist(u,r);return "Joined waitlist";
    }
    @GetMapping("/waitlist") public List<Map<String,Object>> waitlist(HttpSession s) throws SQLException {
        User u=user(s);List<Map<String,Object>> rows=new ArrayList<>();
        try(Connection c=db.getConnection();PreparedStatement p=c.prepareStatement("SELECT w.id,w.user_id,r.name FROM waitlist w JOIN resources r ON r.id=w.resource_id WHERE (?=1 OR w.user_id=?) ORDER BY w.id")){
            p.setInt(1,admin(u)?1:0);p.setInt(2,u.getId());try(ResultSet rs=p.executeQuery()){while(rs.next()) rows.add(Map.of("id",rs.getInt(1),"userId",rs.getInt(2),"resource",rs.getString(3)));}}
        return rows;
    }
    @GetMapping("/calendar") public List<Reservation> calendar(HttpSession s) throws SQLException {return reservations(s).stream().filter(r->List.of("Approved","CheckedIn").contains(r.getStatus())).toList();}
    @GetMapping("/reports") public Map<String,Long> reports(HttpSession s) throws SQLException {
        List<Reservation> rows=reservations(s);Map<String,Long> result=new LinkedHashMap<>();result.put("Total",(long)rows.size());for(String status:List.of("Approved","Pending","Cancelled","CheckedIn","Rejected","NoShow"))result.put(status,rows.stream().filter(r->r.getStatus().equals(status)).count());return result;
    }
    @PostMapping("/resources") public synchronized String saveResource(@RequestParam(defaultValue="0") int id,@RequestParam String name,@RequestParam String location,@RequestParam int capacity,@RequestParam String type,HttpSession s) throws SQLException {
        requireAdmin(s);if(name.isBlank()||location.isBlank()||capacity<1) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        ResourceFactory factory=switch(type){case "Lab"->new LabFactory();case "Equipment"->new EquipmentFactory();case "Study Room"->new RoomFactory();default->throw new ResponseStatusException(HttpStatus.BAD_REQUEST);};
        if(id==0){id=db.getResources().stream().mapToInt(Resource::getId).max().orElse(0)+1;db.addResource(factory.createResource(id,name,location,capacity));}
        else {try(Connection c=db.getConnection();PreparedStatement p=c.prepareStatement("UPDATE resources SET name=?,location=?,capacity=? WHERE id=? AND type=?")){p.setString(1,name);p.setString(2,location);p.setInt(3,capacity);p.setInt(4,id);p.setString(5,type);if(p.executeUpdate()==0)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);}}
        facade.displayCampus();return "Saved";
    }
}
