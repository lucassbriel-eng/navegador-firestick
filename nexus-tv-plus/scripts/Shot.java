import java.awt.image.BufferedImage;
import java.awt.*;
import javax.imageio.ImageIO;
import java.io.*;
import java.util.Base64;
class Shot {
    public static void main(String[] args) throws Exception {
        BufferedImage original=ImageIO.read(new File(args[0]));
        int w=original.getWidth(), h=original.getHeight();
        double scale=900d/Math.max(w,h);
        BufferedImage image=new BufferedImage((int)(w*scale),(int)(h*scale),BufferedImage.TYPE_INT_RGB);
        Graphics2D g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(original,0,0,image.getWidth(),image.getHeight(),null);g.dispose();
        var buffer=new ByteArrayOutputStream();
        ImageIO.write(image,"jpg",buffer);
        String data=Base64.getEncoder().encodeToString(buffer.toByteArray());
        for(int i=0;i<data.length();i+=5000)
            System.out.println("GUIDE_"+args[1]+"="+data.substring(i,Math.min(i+5000,data.length())));
    }
}
