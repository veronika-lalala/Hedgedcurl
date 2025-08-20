import java.util.Arrays;

public class hedgedcurl {
    public static void main(String[] args) {
        int indexFirstUrl=0;
        int timeout=15;
        if (args.length==0){
            System.out.println("Вы не ввели аргументов, введите -h --help для справки ");
            System.exit(200);

        }
        if (args[0].equals("-t") || args[0].equals("--timeout")){
            try{
                timeout=Integer.parseInt(args[1]);
                indexFirstUrl=2;

            }
            catch (NumberFormatException e){
                indexFirstUrl=1;
            }
        }
        if (args[0].equals("-h") || args[0].equals("--help")){
           System.out.println("-h --help  Cправка\n" +
                   "-t --timeout  Длительность таймаута\n"+
                   "URL через пробел");

        }else {

            RequestHandler requestHandler = new RequestHandler(timeout);
            String[] urls = Arrays.copyOfRange(args, indexFirstUrl, args.length);
            requestHandler.work(urls);
        }


    }



}
