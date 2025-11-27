package dnui.mychina1009.action;

import dnui.mychina1009.entity.Article;
import dnui.mychina1009.service.ArticleService;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;
import java.io.File;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.UUID;
@Controller
@RequestMapping("/article")
public class ArticleAction {
    @Autowired
    private ArticleService articleService;

    @Autowired
    private ResourceLoader resourceLoader;

    @GetMapping("/list")
    public String listArticle(Model model,
                              @RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
                              @RequestParam(value = "pageSize", defaultValue = "2") int pageSize) {
        PageInfo<Article> pageInfo = articleService.getArticleListByPage(pageNum, pageSize);
        model.addAttribute("pageInfo", pageInfo);
        System.out.println("分页信息：" + pageInfo);
        return "article_list";
    }

    @GetMapping("/add")
    public String toAddArticle() {
        return "article_add";
    }

    @PostMapping("/upload")
    public String addArticle(Article article,
                             @RequestParam("titlePicFile") MultipartFile titlePicFile,
                             @RequestParam("videoFile") MultipartFile videoFile,
                             HttpServletRequest request) {
        try {
            if (!titlePicFile.isEmpty()) {
                String titlePicPath = saveFile(titlePicFile, request);
                article.setTitlepic(titlePicPath);
            }
            if (!videoFile.isEmpty()) {
                String videoPath = saveFile(videoFile, request);
                article.setVideo(videoPath);
            }
            boolean result = articleService.addArticle(article);
            System.out.println("文章保存结果: " + (result ? "成功" : "失败"));
            return "redirect:/article/list";
        } catch (Exception e) {
            e.printStackTrace();
            return "redirect:/article/add?error=true";
        }
    }

    @GetMapping("/download")
    public ResponseEntity<org.springframework.core.io.Resource> fileDownload(HttpServletRequest request,
                                                                             @RequestParam("filename") String filename) throws Exception {
        Resource resource = resourceLoader.getResource("file:" + request.getServletContext().getRealPath(filename));
        if (!resource.exists()) {
            return ResponseEntity.notFound().build();
        }
        String originalFilename = filename.substring(filename.lastIndexOf("/") + 1);
        String encodedFilename = encodeFilename(request, originalFilename);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDispositionFormData("attachment", encodedFilename);
        return ResponseEntity.ok().headers(headers).body(resource);
    }

    private String saveFile(MultipartFile file, HttpServletRequest request) {
        try {
            String originalFilename = file.getOriginalFilename();
            String uploadDir = "/uploads/";
            String realDirPath = request.getServletContext().getRealPath(uploadDir);
            File dirFile = new File(realDirPath);
            if (!dirFile.exists()) {
                dirFile.mkdirs();
            }
            String uniqueFilename = UUID.randomUUID().toString() + "_" + originalFilename;
            String filePath = realDirPath + File.separator + uniqueFilename;
            file.transferTo(new File(filePath));
            return uploadDir + uniqueFilename;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    private String encodeFilename(HttpServletRequest request, String filename) throws Exception {
        String userAgent = request.getHeader("User-Agent");
        if (userAgent.contains("MSIE") || userAgent.contains("Trident")) {
            filename = URLEncoder.encode(filename, "UTF-8");
        } else {
            filename = new String(filename.getBytes("UTF-8"), "ISO-8859-1");
        }
        return filename;
    }
}

