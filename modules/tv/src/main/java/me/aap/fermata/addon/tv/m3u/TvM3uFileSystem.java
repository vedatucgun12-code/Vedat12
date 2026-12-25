package me.aap.fermata.addon.tv.m3u;

import androidx.annotation.NonNull;

import me.aap.fermata.vfs.m3u.M3uFile;
import me.aap.fermata.vfs.m3u.M3uFileSystem;
import me.aap.utils.async.FutureSupplier;
import me.aap.utils.resource.Rid;

/**
 * @author Andrey Pavlenko
 */
public class TvM3uFileSystem extends M3uFileSystem {
	public static final String SCHEME_TVM3U = "tvm3u";
	private static final TvM3uFileSystem instance = new TvM3uFileSystem();

	public static TvM3uFileSystem getInstance() {
		return instance;
	}

	@Override
	public String getScheme() {
		return SCHEME_TVM3U;
	}

	@NonNull
	@Override
	public FutureSupplier<TvM3uFile> getResource(Rid rid) {
		return super.getResource(rid).cast();
	}

	// Vedat: the playlist that is preset in the TV screen
	public FutureSupplier<TvM3uFile> loadDefault(String name, String url) {
		TvM3uFile f = (TvM3uFile) newFile();
		f.setName(name);
		f.setUrl(url);
		f.setVideo(true);
		f.setMaxAge(M3uFile.M3U_FILE_AGE);
		return load(f).map(m -> f);
	}

	protected TvM3uFile createM3uFile(Rid rid) {
		return new TvM3uFile(rid);
	}
}
