import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.*;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

public class RequestHandler {
    private int timeout;
    private HttpClient client;
    private CompletableFuture<HttpResponse<String>> result;
    private AtomicInteger failCount;
    private int lenFutures;
    private CompletableFuture[] futures;
    public RequestHandler(int defaultTimeout){
        timeout=defaultTimeout;
        client=HttpClient.newHttpClient();
        result=new CompletableFuture<>();
        failCount=new AtomicInteger(0);
        lenFutures=0;
    }
    public void work(String [] urls){
        HttpRequest[] allRequest= Arrays.stream(urls)
                .map(url->buildRequest(url))
                .filter(req->req!=null)
                .toArray(HttpRequest[]::new);
        if (allRequest.length==0){
            System.out.println("Нет корректных url");
            return;
        }

        CompletableFuture<Void> r=result.thenAccept(res->{
                    System.out.println("Status:"+res.statusCode());
                    correctOutputHeaders(res.headers().map());
                    System.out.println("Body:\n"+res.body());

        }).exceptionally(ex->
        {
            Throwable cause=ex.getCause();
            if (cause instanceof HttpTimeoutException){
                System.exit(228);
            }
            else{
                System.out.println("Все запросы завершились с ошибкой");
                System.exit(200);
            }
            return null;
        });


        lenFutures=allRequest.length;
        futures=new CompletableFuture[lenFutures];
        for (int i=0;i<lenFutures;i++){
            futures[i]=sendResponse(allRequest[i]);
        }

        r.join();


    }
    private HttpRequest buildRequest(String url){
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(new URI(url))
                    .GET()
                    .timeout(Duration.ofSeconds(timeout))
                    .build();
            return request;
        } catch (URISyntaxException e) {
            System.out.println("некорректный url "+url);
            return null;
        }
    }

    private CompletableFuture<HttpResponse<String>> sendResponse (HttpRequest request) {

            CompletableFuture<HttpResponse<String>> response=client.sendAsync(request, HttpResponse.BodyHandlers.ofString());
            response.thenAccept(res->
            {
                if(!result.isDone()){
                    for (CompletableFuture future : futures){
                        System.out.println(future.isDone());
                        if (future!=response && !future.isDone()){
                            future.cancel(true);
                        }
                    }
                    result.complete(res);
                }

            });
            response.exceptionally(ex->{
                if (!(ex  instanceof CancellationException)) {

                    if (failCount.incrementAndGet() == lenFutures && !result.isDone()) {
                        result.completeExceptionally(ex);
                    }

                }
                return null;
            });
            return response;


    }
    private void  correctOutputHeaders (Map<String, List<String>> headers){
        for (Map.Entry<String,List<String>> i : headers.entrySet()) {
            System.out.printf("%s: %s %n",reformatHeader(i.getKey()),i.getValue());
        }
    }
    private String reformatHeader(String head){
        StringBuilder correctHead = new StringBuilder();
        int startIndex = 0;
        int dashIndex=head.indexOf('-',startIndex);
        while(dashIndex!=-1){

            correctHead.append(head.substring(startIndex,startIndex+1).toUpperCase());
            correctHead.append(head, startIndex+1, dashIndex+1);
            startIndex=dashIndex+1;
            dashIndex=head.indexOf('-',startIndex);


        }
        correctHead.append(head.substring(startIndex, startIndex + 1).toUpperCase()).append(head.substring(startIndex + 1));
        return correctHead.toString();

    }
}

