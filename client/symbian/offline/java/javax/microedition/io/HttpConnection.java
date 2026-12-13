package javax.microedition.io;
public interface HttpConnection extends StreamConnection {
    int HTTP_OK=200;String GET="GET",POST="POST";
    void setRequestMethod(String method)throws java.io.IOException;void setRequestProperty(String key,String value)throws java.io.IOException;
    int getResponseCode()throws java.io.IOException;long getLength();String getHeaderField(String key)throws java.io.IOException;
}
