package ir.deathamir.hokm;
import android.app.Activity;
import android.os.Bundle;
import android.webkit.*;
public class Main extends Activity {
    public void onCreate(Bundle state) {
        super.onCreate(state);
        WebView view = new WebView(this);
        view.setWebChromeClient(new WebChromeClient());
        view.getSettings().setJavaScriptEnabled(true);
        view.getSettings().setDomStorageEnabled(true);
        view.getSettings().setAllowFileAccess(true);
        view.getSettings().setAllowUniversalAccessFromFileURLs(false);
        setContentView(view);
        view.loadUrl("file:///android_asset/index.html");
    }
}
