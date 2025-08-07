package View;

import Entity.TableName;
import Search_Engine.Spider;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jdbm.helper.FastIterator;
import jdbm.htree.HTree;

import java.io.IOException;

@WebServlet("/AutoFilled")
public class AutoFilledServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String query = req.getParameter("query");
        Spider spider = Spider.getSpider();
        HTree words = spider.getTable(TableName.Word);
        StringBuilder s = new StringBuilder();
        FastIterator keys = words.keys();
        String key;
        int i = 0;
        s.append("[");
        while((key=(String)keys.next())!=null){
            if(i>=10){
                break;
            }
            //[{"keyword":"key"},...]
            if(key.startsWith(query)){
                s.append("{\"keyword\":\""+key+"\"},");
                i++;
            }
        }
        resp.setContentType("text/html");
        if(s.length()==1){
            resp.getWriter().print("");
        }
        else{
            resp.getWriter().print(s.subSequence(0,s.length()-1)+"]");
        }

    }
}
