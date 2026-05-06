package com.labnex.app.helpers;

import android.content.Context;
import android.graphics.drawable.Drawable;
import com.bumptech.glide.Glide;
import com.bumptech.glide.RequestBuilder;
import com.bumptech.glide.load.model.GlideUrl;
import com.bumptech.glide.load.model.LazyHeaders;
import com.labnex.app.core.CoreApplication;

/**
 * @author mmarif
 */
public class ImageLoader {

	public static RequestBuilder<Drawable> loadWithAuth(Context context, Object url) {

		if (url == null) {
			return Glide.with(context).load((String) null);
		}

		String urlString = url.toString();
		String token = null;
		String instanceUrl = null;
		if (context.getApplicationContext() instanceof CoreApplication) {
			CoreApplication app = (CoreApplication) context.getApplicationContext();
			if (app.currentAccount != null) {
				token = app.currentAccount.getAccount().getToken();
				instanceUrl = app.currentAccount.getAccount().getInstanceUrl();
			}
		}

		if (token != null && instanceUrl != null && isSameHost(urlString, instanceUrl)) {

			LazyHeaders.Builder headers = new LazyHeaders.Builder();
			String cookie =
					SharedPrefDB.getInstance(context.getApplicationContext())
							.getString("gitlab_cookie");
			if (!cookie.isEmpty()) {
				headers.addHeader("Cookie", cookie);
			}
			headers.addHeader("PRIVATE-TOKEN", token);

			GlideUrl glideUrl = new GlideUrl(urlString, headers.build());
			return Glide.with(context).load(glideUrl);
		}

		return Glide.with(context).load(urlString);
	}

	private static boolean isSameHost(String urlString, String instanceUrl) {
		try {
			java.net.URL url = new java.net.URL(urlString);
			java.net.URL instance = new java.net.URL(instanceUrl);
			return url.getHost().equalsIgnoreCase(instance.getHost());
		} catch (Exception e) {
			return urlString.startsWith(instanceUrl.replaceAll("/$", ""));
		}
	}
}
