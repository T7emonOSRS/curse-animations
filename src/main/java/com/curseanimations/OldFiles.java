package com.curseanimations;

import com.google.gson.Gson;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.util.Filepath;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * The game's own models, animations and pictures from 2012. They aren't part of this plugin, so they're downloaded from two
 * public archives if the player asks for them. That happens only once: after that, they're in the plugin's folder.
 */
@Slf4j
@Singleton
@RequiredArgsConstructor(onConstructor = @__(@Inject))
class OldFiles
{
	/** This is one exact version of the archive, so nothing in it ever changes. */
	private static final HttpUrl ARCHIVE = HttpUrl.get("https://raw.githubusercontent.com/fooliosissir-cmd/"
		+ "BurialGrounds-CacheSource/9e6a02785e56109f4cfa71ad0daa5598a29e1491/");
	private static final HttpUrl OPENRS2 = HttpUrl.get("https://archive.openrs2.org/caches/runescape/");
	private static final String MODEL = "models/%d.glb";
	private static final String ANIMATION = "config_seq/%d.json";
	private static final String FRAMES = "anims/%d.glb";
	/** The files with the frames of all animations that are needed. */
	private static final int[] FRAME_FILES = {13, 207, 210, 219, 300, 446, 1003, 1747, 1749, 1768, 1771, 1868, 2183,
		2390, 2426, 2572, 2574, 2584, 2890, 2920, 2922, 2923, 3216, 3218, 3353, 3403, 3476, 3737};
	/** How long to wait before trying again if a download fails, in minutes. */
	private static final int RETRY = 5;

	private final OkHttpClient okHttpClient;
	private final Gson gson;
	private final ScheduledExecutorService executor;
	/** Null if they aren't there, or not yet. */
	@Getter
	@Nullable
	private volatile OldLibrary library;
	/** Counts how often this was started or stopped, to know when something isn't needed any more. */
	private final AtomicInteger run = new AtomicInteger();

	/**
	 * Loads everything in the background, and downloads it first if necessary.
	 *
	 * @param folder where the files are
	 * @param ready is called when everything is there
	 * @param report is called with something to tell the player
	 */
	void start(Filepath folder, Runnable ready, Consumer<String> report)
	{
		int thisRun = run.incrementAndGet();
		executor.execute(() -> load(folder, () -> run.get() == thisRun, ready, report));
	}

	synchronized void stop()
	{
		run.incrementAndGet();
		library = null;
	}

	private synchronized boolean finish(OldLibrary library, BooleanSupplier needed, Runnable ready)
	{
		if (!needed.getAsBoolean())
		{
			return false; // it was turned off in the meantime
		}
		this.library = library;
		ready.run();
		return true;
	}

	private void load(Filepath folder, BooleanSupplier needed, Runnable ready, Consumer<String> report)
	{
		if (!needed.getAsBoolean())
		{
			return;
		}

		List<String> missing = new ArrayList<>();
		for (String path : getPaths())
		{
			if (!getFile(folder, path).isFile())
			{
				missing.add(path);
			}
		}
		if (missing.isEmpty())
		{
			read(folder, needed, ready, report);
			return;
		}

		report.accept("Downloading the models and animations of 2012...");
		AtomicInteger left = new AtomicInteger(missing.size());
		AtomicBoolean failed = new AtomicBoolean();
		Consumer<Boolean> done = success ->
		{
			failed.compareAndSet(false, !success);
			if (left.decrementAndGet() == 0)
			{
				if (failed.get())
				{
					retry(folder, needed, ready, report);
				}
				else
				{
					executor.execute(() ->
					{
						if (read(folder, needed, ready, report))
						{
							report.accept("The models and animations of 2012 are ready.");
						}
					});
				}
			}
		};
		missing.forEach(path -> download(folder, path, done));
	}

	private void retry(Filepath folder, BooleanSupplier needed, Runnable ready, Consumer<String> report)
	{
		if (needed.getAsBoolean())
		{
			report.accept("Couldn't download the models and animations of 2012. Trying again in " + RETRY + " minutes.");
			executor.schedule(() -> load(folder, needed, ready, report), RETRY, TimeUnit.MINUTES);
		}
	}

	private void download(Filepath folder, String path, Consumer<Boolean> done)
	{
		HttpUrl url = path.startsWith(OpenRs2.PREFIX)
			? OPENRS2.newBuilder().addPathSegments(path.substring(OpenRs2.PREFIX.length())).build()
			: ARCHIVE.newBuilder().addPathSegments(path).build();
		Request request = new Request.Builder().url(url).build();
		okHttpClient.newCall(request).enqueue(new Callback()
		{
			@Override
			public void onFailure(Call call, IOException e)
			{
				log.debug("Couldn't download {}", path, e);
				done.accept(false);
			}

			@Override
			public void onResponse(Call call, Response response)
			{
				try (response)
				{
					if (!response.isSuccessful() || response.body() == null)
					{
						throw new IOException("The archive said " + response.code());
					}
					save(folder, path, response.body().bytes());
					done.accept(true);
				}
				catch (IOException e)
				{
					log.debug("Couldn't save {}", path, e);
					done.accept(false);
				}
			}
		});
	}

	/** Only leaves a file behind if all of it is there. */
	private static void save(Filepath folder, String path, byte[] contents) throws IOException
	{
		folder.createDirectories();
		Filepath part = folder.createTempFile("part", ".tmp");
		try
		{
			part.write(contents);
			Filepath file = getFile(folder, path);
			file.deleteIfExists();
			part.moveTo(file);
		}
		finally
		{
			part.deleteIfExists();
		}
	}

	private static Filepath getFile(Filepath folder, String path)
	{
		return folder.joinSegment(path.replace('/', '-'));
	}

	/** @return whether everything is there now */
	private boolean read(Filepath folder, BooleanSupplier needed, Runnable ready, Consumer<String> report)
	{
		if (!needed.getAsBoolean())
		{
			return false;
		}

		String path = null;
		try
		{
			Map<String, OldPicture> pictures = new HashMap<>();
			for (String picture : getPictures())
			{
				path = picture;
				pictures.put(picture, new OldPicture(readFile(folder, picture)));
			}
			Map<Integer, OldModel> models = new HashMap<>();
			for (int id : getModels())
			{
				path = getModelPath(id);
				byte[] file = readFile(folder, path);
				OldModel model = OpenRs2.isFrom(id) ? new OldModel(new GameModel(file)) : new OldModel(gson, file);
				models.put(id, CutOut.cut(model, pictures::get));
			}
			Map<Integer, Glb> frames = new HashMap<>();
			for (int id : FRAME_FILES)
			{
				path = String.format(FRAMES, id);
				frames.put(id, new Glb(gson, readFile(folder, path)));
			}
			Map<Integer, OldAnimation> animations = new HashMap<>();
			for (int id : getAnimations())
			{
				path = String.format(ANIMATION, id);
				animations.put(id, new OldAnimation(gson, readFile(folder, path), frames));
			}
			return finish(new OldLibrary(models, animations, pictures), needed, ready);
		}
		catch (IOException | RuntimeException e)
		{
			// it could have been damaged, so get a new one
			log.warn("Couldn't read {}", path, e);
			delete(folder, path);
			retry(folder, needed, ready, report);
			return false;
		}
	}

	private static byte[] readFile(Filepath folder, String path) throws IOException
	{
		try (InputStream file = getFile(folder, path).openInputStream())
		{
			return file.readAllBytes();
		}
	}

	private static void delete(Filepath folder, String path)
	{
		try
		{
			getFile(folder, path).deleteIfExists();
		}
		catch (IOException e)
		{
			log.debug("Couldn't delete {}", path, e);
		}
	}

	private static List<String> getPaths()
	{
		List<String> paths = new ArrayList<>();
		getModels().forEach(id -> paths.add(getModelPath(id)));
		getAnimations().forEach(id -> paths.add(String.format(ANIMATION, id)));
		for (int id : FRAME_FILES)
		{
			paths.add(String.format(FRAMES, id));
		}
		paths.addAll(getPictures());
		return paths;
	}

	private static List<String> getPictures()
	{
		List<String> pictures = new ArrayList<>(OverheadCurse.getPictures());
		pictures.addAll(PrayerBook.getPictures());
		pictures.addAll(CutOut.getPictures());
		pictures.addAll(Hitsplats.getPictures());
		return pictures;
	}

	private static String getModelPath(int id)
	{
		return OpenRs2.isFrom(id) ? OpenRs2.getPath(id) : String.format(MODEL, id);
	}

	private static Set<Integer> getModels()
	{
		Set<Integer> models = new TreeSet<>(OldKit.getModels());
		models.addAll(Look.getModels());
		models.addAll(Weapon.getModels());
		models.addAll(Icon.getModels());
		models.addAll(Special.getModels());
		models.addAll(SpellEffect.getModels());
		models.add(Outfit.BOW);
		return models;
	}

	private static Set<Integer> getAnimations()
	{
		Set<Integer> animations = new TreeSet<>(Weapon.getAnimations());
		animations.addAll(Special.getAnimations());
		animations.addAll(SpellEffect.getAnimations());
		animations.addAll(GoliathGloves.ANIMATIONS);
		animations.add(Combat.BOW_SHOT);
		return animations;
	}
}
