package com.devtrack.backend.controller;
import com.devtrack.backend.dto.ApiResponse;
import com.devtrack.backend.exception.BadRequestException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.multipart.MultipartFile;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
@RestController
@RequestMapping("/api/profile/photo")
public class ProfilePhotoController {
 private final JdbcTemplate db;
 public ProfilePhotoController(JdbcTemplate db){this.db=db;}
 private long id(Authentication a){return Long.parseLong(a.getName());}
 @GetMapping public ResponseEntity<byte[]> get(Authentication a){var rows=db.query("SELECT photo FROM profile_photos WHERE user_id=?",(rs,n)->rs.getBytes(1),id(a));return rows.isEmpty()?ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build():ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.IMAGE_JPEG).body(rows.getFirst());}
 @PostMapping public ApiResponse<Void> upload(Authentication a,@RequestParam("photo") MultipartFile file){if(file.isEmpty()||file.getSize()>2*1024*1024)throw new BadRequestException("Choose an image under 2 MB");try(var input=ImageIO.createImageInputStream(new ByteArrayInputStream(file.getBytes()))){if(input==null)throw new BadRequestException("Invalid image");var readers=ImageIO.getImageReaders(input);if(!readers.hasNext())throw new BadRequestException("Choose a JPEG or PNG image");var reader=readers.next();try{reader.setInput(input,true,true);String format=reader.getFormatName();if(!format.equalsIgnoreCase("jpeg")&&!format.equalsIgnoreCase("png"))throw new BadRequestException("Choose a JPEG or PNG image");int w=reader.getWidth(0),h=reader.getHeight(0);if(w<1||h<1||w>4096||h>4096||(long)w*h>8000000)throw new BadRequestException("Image dimensions too large");var original=reader.read(0);int side=Math.min(w,h);var resized=new BufferedImage(256,256,BufferedImage.TYPE_INT_RGB);var g=resized.createGraphics();try{g.setColor(Color.WHITE);g.fillRect(0,0,256,256);g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);int x=(w-side)/2,y=(h-side)/2;g.drawImage(original,0,0,256,256,x,y,x+side,y+side,null);}finally{g.dispose();}var bytes=new ByteArrayOutputStream();if(!ImageIO.write(resized,"jpeg",bytes))throw new BadRequestException("Unable to encode photo");db.update("INSERT INTO profile_photos(user_id,photo) VALUES(?,?) ON DUPLICATE KEY UPDATE photo=VALUES(photo)",id(a),bytes.toByteArray());return ApiResponse.success("Photo saved",null);}finally{reader.dispose();}}catch(IOException e){throw new BadRequestException("Invalid image");}}
 @DeleteMapping public ApiResponse<Void> remove(Authentication a){db.update("DELETE FROM profile_photos WHERE user_id=?",id(a));return ApiResponse.success("Uploaded photo removed",null);}
}
