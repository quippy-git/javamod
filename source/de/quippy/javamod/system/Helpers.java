/*
 * @(#) Helpers.java
 *
 * Created on 22.04.2006 by Daniel Becker
 *
 *-----------------------------------------------------------------------
 *  This program is free software; you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation; either version 3 of the License, or
 *  (at your option) any later version.
 *
 *  This program is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program; if not, write to the Free Software
 *  Foundation, Inc., 675 Mass Ave, Cambridge, MA 02139, USA.
 *----------------------------------------------------------------------
 */
package de.quippy.javamod.system;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.DisplayMode;
import java.awt.Font;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.dnd.DnDConstants;
import java.awt.dnd.DropTarget;
import java.awt.dnd.DropTargetDropEvent;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PushbackInputStream;
import java.io.Reader;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLDecoder;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.StringTokenizer;

import javax.sound.midi.MidiDevice;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.MidiUnavailableException;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.Line;
import javax.sound.sampled.Mixer;
import javax.sound.sampled.Mixer.Info;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.TargetDataLine;
import javax.swing.JFileChooser;
import javax.swing.filechooser.FileFilter;

import de.quippy.javamod.main.gui.components.ProgressDialog;
import de.quippy.javamod.main.gui.tools.FileChooserResult;
import de.quippy.javamod.main.gui.tools.PlaylistDropListener;

/**
 * @author Daniel Becker
 * @since 22.04.2006
 */
public class Helpers
{
    /**
	 * Constructor for Helpers, not used!
	 */
	private Helpers()
	{
		super();
	}

	/** Version Information */
	public static final String VERSION = "V3.9.8";
	public static final String PROGRAM = "Java Mod Player";
	public static final String FULLVERSION = PROGRAM+' '+VERSION;
	public static final String COPYRIGHT = "© by Daniel Becker since 2006";

	public static final String USER_AGENT = "JavaMod/"+VERSION;

	public static final String VERSION_URL = "https://quippy.de/modplayer/javamod_version.txt";
	public static final String JAVAMOD_URL = "https://quippy.de/modplayer/javamod.jar";

	/** Codepages used when reading mod files */
	public static final String CODING_GUI = "cp850";
	public static final String CODING_COMMANLINE = "cp1252";
	/** Default value - changes whether SWING or command line */
	public static String currentCoding = CODING_GUI;
	/** Codepages used when reading playlist files */
	public static final String CODING_M3U = "cp1252"; // ISO-8859-15 is not the same as cp1252 - 0x80> is only defined in cp1252
	/** Codepage used when reading from the web */
	public static final String CODING_UTF8 = "UTF-8";
	/** Codepage used when reading from ICY Input-Streams*/
	public static final String CODING_ICY = "ISO-8859-1";

	public static final String DEFAULTFONTPATH = "/de/quippy/javamod/main/gui/ressources/lucon.ttf";
	private static Font DIALOG_FONT = null;
    private static Font TEXTAREA_FONT = null;

    // This is needed only once...
    public static final String EMPTY_STING = "";

	/**
	 * HomeDir is the property of the system value "user.home".
	 * With Applets this value is unreadable (SecurityException)
	 */
	public static String HOMEDIR;
	static
	{
		try
		{
			HOMEDIR = System.getProperty("user.home");
		}
		catch (final Throwable ex1)
		{
			try
			{
				HOMEDIR = System.getProperty("java.io.tmpdir");
			}
			catch (final Throwable ex2)
			{
				Log.error("Could not set home dir", ex2);
				HOMEDIR = EMPTY_STING;
			}
		}
	}

	/**
	 * Retrieve the current TextArea Font
	 * @return
	 * @since 12.01.2016
	 */
	public static Font getTextAreaFont()
	{
		if (TEXTAREA_FONT==null)
		{
			try
			{
				final InputStream is = Helpers.class.getResourceAsStream(Helpers.DEFAULTFONTPATH);
				final Font font = Font.createFont(Font.TRUETYPE_FONT, is);
				TEXTAREA_FONT = font.deriveFont(10.0f);
			}
			catch (final Exception ex)
			{
				Log.error("Could not load font!", ex);
				TEXTAREA_FONT = new Font(Font.MONOSPACED, Font.PLAIN, 10);
			}
		}
		return TEXTAREA_FONT;
	}
	/**
	 * Retrieve the current Dialog Font
	 * @return
	 * @since 12.01.2016
	 */
	public static Font getDialogFont()
	{
		if (DIALOG_FONT==null)
		{
			DIALOG_FONT = new Font(Font.DIALOG, Font.PLAIN, 10);
		}
		return DIALOG_FONT;
	}

	/**
	 * It's ridiculous, but with the GUI we need cp850 but with
	 * the commandline we need cp1252. Unbelievable...
	 * @since 02.07.2006
	 * @param gui
	 */
	public static void setCoding(final boolean gui)
	{
		currentCoding = (gui)?CODING_GUI:CODING_COMMANLINE;
	}

	/**
	 * VU-Meter constants
	 */
	public static final String SCROLLY_BLANKS = "     ";


	/* SERVICE METHODS -------------------------------------------------------*/
	/**
	 * Loads a C-Type String. In C/C++ strings end with a NULL-byte. We search for it
	 * and skip the rest. Furthermore we convert to UNICODE
	 * By the way: sometimes the C-Strings are not terminated. We need to do that
	 * ourself then!
	 * @param input
	 * @param start
	 * @param length
	 * @return
	 */
	public static String retrieveAsString(final byte[] input, final int start, final int length)
	{
		return retrieveAsString(input, start, length, currentCoding);
	}
	/**
	 * Loads a C-Type String. In C/C++ strings end with a NULL-byte. We search for it
	 * and skip the rest. Furthermore we convert to UNICODE
	 * By the way: sometimes the C-Strings are not terminated. We need to do that
	 * ourself then!
	 * @param input
	 * @param start
	 * @param len
	 * @param coding
	 * @return
	 */
	public static String retrieveAsString(final byte[] input, final int start, final int len, final String coding)
	{
		int length = len;
		if (length<=0) return EMPTY_STING;
		// keep in bounds of the source array...
		if (start+length>=input.length) length = input.length - start;

		String str = null;
		if (coding!=null)
		{
			try
			{
				str = new String(input, start, length, coding);
			}
			catch (final UnsupportedEncodingException ex)
			{
				/* NOOP */
			}
		}

		if (str==null) str = new String(input, start, length);

		// find a null byte and delete it
		final StringBuilder b = new StringBuilder(str);
		int index = 0;
		while (index<b.length() && b.charAt(index)!=0)
		{
			if (b.charAt(index)=='\r')
			{
				// check for '\r\n' or '\r'
				if (index+1<b.length() && b.charAt(index+1)=='\n')
					b.setCharAt(index, ' ');
				else
					b.setCharAt(index, '\n');
			}
			else
			if (b.charAt(index)<0x20) b.setCharAt(index, ' ');
			index++;
		}
		b.delete(index, b.length());
		return b.toString();
	}
	/**
	 * Converts a string to an array of bytes with the length specified
	 * @since 23.12.2008
	 * @param str the string to convert
	 * @param length the size of the byte array
	 * @return the array of bytes converted from the string
	 */
	public static byte[] getBytesFromString(final String str, final int length, final String coding)
	{
		final byte[] result = new byte [length];
		int len = str.length();
		if (len>length) len = length;
		try
		{
			System.arraycopy(str.getBytes(coding), 0, result, 0, len);
		}
		catch (final UnsupportedEncodingException ex)
		{
			System.arraycopy(str.getBytes(), 0, result, 0, len);
		}
		return result;
	}
	/**
	 * Converts the encoding of a String.
	 * @since 03.12.2024
	 * @param src the string to convert
	 * @param srcEncoding the source encoding - might be null
	 * @param trgtEncoding the target encoding
	 * @return a new string with target encoding or the original string if conversion failed or src is null
	 */
	public static final String convertStringEncoding(final String src, final String srcEncoding, final String trgtEncoding)
	{
		if (src!=null)
		{
			try
			{
				return new String((srcEncoding==null)?src.getBytes():src.getBytes(srcEncoding), trgtEncoding);
			}
			catch (UnsupportedEncodingException ex)
			{
			}
		}
		return src;
	}
	/**
	 * Search the data byte array for the first occurrence of the byte array pattern within given boundaries.
	 * Implementation of the Knuth-Morris-Pratt Pattern Matching Algorithm
	 * @param data
	 * @param start First index in data
	 * @param stop Last index in data so that stop-start = length
	 * @param pattern What is being searched. '*' can be used as wildcard for "ANY character"
	 * @return
	 */
	public static int indexOf(final byte[] data, final int start, final int stop, final byte[] pattern)
	{
		if (data == null || pattern == null) return -1;
		final int[] failure = computeFailure(pattern);
		int j = 0;
		for (int i=start; i<stop; i++)
		{
			while (j>0 && (pattern[j]!='*' && pattern[j]!=data[i])) j = failure[j-1];
			if (pattern[j]=='*' || pattern[j]==data[i]) j++;
			if (j == pattern.length) return i - pattern.length + 1;
		}
		return -1;
	}

	/**
	 * Computes the failure function using a boot-strapping process,
	 * where the pattern is matched against itself.
	 */
	private static int[] computeFailure(final byte[] pattern)
	{
		final int[] failure = new int[pattern.length];

		int j = 0;
		for (int i=1; i<pattern.length; i++)
		{
			while (j>0 && pattern[j]!=pattern[i]) j = failure[j-1];
			if (pattern[j] == pattern[i]) j++;
			failure[i] = j;
		}

		return failure;
	}

	//*************** UI *************
	public static String getHTMLColorString(final Color color)
	{
		String htmlColor = Integer.toHexString(color.getRGB());
		if (htmlColor.length()>6) htmlColor = htmlColor.substring(htmlColor.length() - 6);
		return htmlColor;
	}
	private static Insets DEFAULT_INSETS = new Insets(4, 4, 4, 4);
	public static Insets NULL_INSETS = new Insets(0,0,0,0);
	/**
	 * @since 22.06.2006
	 * @param gridx
	 * @param gridy
	 * @param gridheight
	 * @param gridwidth
	 * @param fill
	 * @param anchor
	 * @param weightx
	 * @param weighty
	 * @return
	 */
	public static GridBagConstraints getGridBagConstraint(final int gridx, final int gridy, final int gridheight, final int gridwidth, final int fill, final int anchor, final double weightx, final double weighty)
	{
		return getGridBagConstraint(gridx, gridy, gridheight, gridwidth, fill, anchor, weightx, weighty, DEFAULT_INSETS);
	}
	/**
	 * @since 22.07.2015
	 * @param gridx
	 * @param gridy
	 * @param gridheight
	 * @param gridwidth
	 * @param fill
	 * @param anchor
	 * @param weightx
	 * @param weighty
	 * @param insets
	 * @return
	 */
	public static GridBagConstraints getGridBagConstraint(final int gridx, final int gridy, final int gridheight, final int gridwidth, final int fill, final int anchor, final double weightx, final double weighty, final Insets insets)
	{
		final GridBagConstraints constraints = new GridBagConstraints();
		constraints.gridx = gridx;
		constraints.gridy = gridy;
		constraints.gridheight = gridheight;
		constraints.gridwidth = gridwidth;
		constraints.fill = fill;
		constraints.anchor = anchor;
		constraints.weightx = weightx;
		constraints.weighty = weighty;
		constraints.insets = insets;
		return constraints;
	}
	/**
	 * Get the location for centered Dialog
	 * @since 22.06.2006
	 * @param centerThis
	 * @return
	 */
    public static Point getFrameCenteredLocation(final Component centerThis, final Component parent)
	{
    	final Dimension screenSize = (parent==null)?Toolkit.getDefaultToolkit().getScreenSize():parent.getSize();

		int x = (screenSize.width - centerThis.getWidth()) >> 1;
		int y = (screenSize.height - centerThis.getHeight()) >> 1;

		if (parent!=null)
		{
			x+=parent.getX();
			y+=parent.getY();
		}
		if (x<0) x=0;
		if (y<0) y=0;

		return new Point(x, y);
	}
    /**
     * @since 25.01.2022
     * @param c
     * @return DisplayMode of graphical context of given component
     */
    public static DisplayMode getScreenInfoOf(final Component c)
    {
		final GraphicsConfiguration gc = c.getGraphicsConfiguration();
		if (gc!=null)
		{
			final GraphicsDevice gd = gc.getDevice();
			if (gd!=null)
				return gd.getDisplayMode();
		}
		return null;
    }
    /**
     * @since 25.01.2022
     * @param c
     * @return array if GraphicsDevices
     */
    public static GraphicsDevice[] getScreenInfos(final Component c)
    {
		final GraphicsEnvironment env = GraphicsEnvironment.getLocalGraphicsEnvironment();
		if (env!=null)
			return env.getScreenDevices();
		return null;
    }
	/**
	 * Register the droplistener to all components...
	 * @since: 12.10.2007
	 * @param list ArrayList of resulting DropTarget-Classes
	 * @param basePanel
	 * @param myListener
	 */
	public static void registerDropListener(final ArrayList<DropTarget> list, final Container basePanel, final PlaylistDropListener myListener)
	{
		list.add(new DropTarget(basePanel, DnDConstants.ACTION_COPY_OR_MOVE, myListener));

    	final Component[] components = basePanel.getComponents();
	    for (final Component component : components)
		{
		    if (component instanceof Container)
		    	registerDropListener(list, (Container)component, myListener);
		    else
		    	list.add(new DropTarget(component, DnDConstants.ACTION_COPY_OR_MOVE, myListener));
	    }
	}
	/**
	 * @since 11.07.2020
	 * @param bReader
	 * @return
	 */
	public static List<File> readLinesFromFlavor(final BufferedReader bReader)
	{
		final List<File> list = new ArrayList<>();
		try
		{
			String line;
			while ((line = bReader.readLine()) != null)
			{
				try
				{
					// kde seems to append a 0 char to the end of the reader
					if (line.charAt(0)=='\0') continue;

					// Furthermore KDE get's confused with encoding the URL of
					// some files. So we do it manually.
					// Funny is that File.toURL() works fine!
					String fileString = Helpers.createStringFromURLString(line);
					final int protocollIndex = fileString.indexOf("://");
					if (protocollIndex>-1) fileString = fileString.substring(protocollIndex+3);

					final File file = new File(fileString);
					list.add(file);
				}
				catch (final Exception ex)
				{
					Log.error("Error with " + line + ": ", ex);
				}
			}
		}
		catch (final IOException ex)
		{
			Log.error("Helpers:readLinesFromFlavor", ex);
		}
		return list;
	}
	/**
	 * Because of a KDE bug, preventing some files to be correctly
	 * URL encoded, we need to do some things by hand
	 * Therefore we first try to read the files ourself and convert
	 * back manually.
	 * On Windows however, we only get a javaFileListFlavor
	 * @since 11.07.2020
	 * @param dtde
	 * @return
	 */
	public static List<?> getDropData(final DropTargetDropEvent dtde)
	{
		List<?> files = null;
        boolean handled = false;
		try
		{
			final Transferable transferable = dtde.getTransferable();
			if (transferable.isDataFlavorSupported(DataFlavor.javaFileListFlavor) && (dtde.getDropAction() & DnDConstants.ACTION_COPY_OR_MOVE)!=0)
			{
                dtde.acceptDrop(DnDConstants.ACTION_COPY_OR_MOVE);

				// Check, if we have a flavor to read manually from
				final DataFlavor[] flavors = transferable.getTransferDataFlavors();
                for (int flv=0; flv<flavors.length && !handled; flv++)
                {
                	final DataFlavor flavor = flavors[flv];

                	// KDE BUG: check for flavors to manually read from
                	if (flavor.isRepresentationClassReader())
                    {
                        final Reader reader = flavor.getReaderForText(transferable);
						files = Helpers.readLinesFromFlavor(new BufferedReader(reader));
						handled = true; // we are already satisfied
                    }
                }
                if (!handled) // no readable flavor was found - use the javaFileListFlavor
                {
    				final Object userObject = transferable.getTransferData(DataFlavor.javaFileListFlavor);
    				if (userObject!=null && userObject instanceof List<?>)
    				{
						files = ((List<?>)userObject);
						handled = true;
                	}
                }
			}
			else
				dtde.rejectDrop();
		}
		catch (final Throwable ex)
		{
			Log.error("Helpers::handleDrop", ex);
		}
		finally
		{
			dtde.dropComplete(handled);
		}
		return files;
	}
	/**
	 * Will verify if a stream is UTF-8 or not. If is UTF-8 and contains BOM,
	 * skip that BOM.
	 * If a text file can be decoded with UTF-8, it can be a false positive with
	 * UTF-8 character encoding on purpose (two separate characters). Without
	 * BOM we cannot say! 
	 * @since 04.12.2026
	 * @param url
	 * @return the input stream to the resource
	 * @throws IOException
	 */
	public static InputStreamReader openTextfileStream(final URL url) throws IOException
	{
		// Check for a BOM
		PushbackInputStream in = null;
		boolean hasBOM = false;
		try
		{
			in = new PushbackInputStream(url.openStream(), 3);
			hasBOM = (in.read()&0xFF)==0xEF && (in.read()&0xFF)==0xBB && (in.read()&0xFF)==0xBF;
			in.close(); in = null;
		}
		catch (IOException | RuntimeException ex)
		{
			hasBOM = false;
		}
		finally
		{
			if (in!=null) try { in.close(); } catch (IOException ignored) { /* NOOP */ }
		}

		// Now verify the whole file if readable with UTF-8
		// which it is definitely if BOM is present
		boolean isUTF8 = hasBOM;
		if (!hasBOM) // without BOM, verify whole file
		{
			Reader reader = null;
			try
			{
				final CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder()
						.onMalformedInput(CodingErrorAction.REPORT)
						.onUnmappableCharacter(CodingErrorAction.REPORT);
				reader = new BufferedReader(new InputStreamReader(url.openStream(), decoder));
				while (reader.read()!=-1) { /* Only validation, nothing is kept */ }
				reader.close(); reader = null;

				isUTF8 = true;
			}
			catch (CharacterCodingException e)
			{
				isUTF8 = false;
			}
			finally
			{
				if (reader!=null) try { reader.close(); } catch (IOException ignored) { /* NOOP */ }
			}
		}

		// Now open accordingly and skip BOM again
		if (isUTF8)
		{
			InputStream input = null;
			try
			{
				input = url.openStream();
				if (hasBOM)
				{
				    if ((input.read()&0xFF)!=0xEF || (input.read()&0xFF)!=0xBB || (input.read()&0xFF)!=0xBF)
			        {
				    	// Huh?! This should not happen. But do we want to throw an exception or just reopen it?
				    	//input.close(); input = url.openStream();
			            throw new IOException("File changed - UTF-8 BOM is suddenly missing");
			        }
				}
			    final InputStreamReader result = new InputStreamReader(input, Helpers.CODING_UTF8);
				input = null; // to delegate close action to caller and do not close in finally block, as we are fine!  
				return result;
			}
			finally
			{
				if (input!=null) try { input.close(); } catch (IOException ignored) { /* NOOP */ }
			}
		}
		return new InputStreamReader(url.openStream(), Helpers.CODING_M3U);
	}
	/**
	 * Compares to URLs and returns true, if they are equal and OK. This is done via
	 * the URI - as URLs do a domain name lookup which will block if no
	 * DNS Lookup is possible
	 * @since 01.04.2012
	 * @param url1
	 * @param url2
	 * @return
	 * @throws URISyntaxException
	 */
	public static boolean isEqualURL(final URL url1, final URL url2)
	{
		if (url1!=null && url2!=null)
		{
			try
			{
				final URI uri1 = url1.toURI();
				final URI uri2 = url2.toURI();
				return uri1.equals(uri2);
			}
			catch (final URISyntaxException ex)
			{
				/* NOOP */
			}
		}
		return false;
	}
	/**
	 * Will try to create an URL based on the given File. This File does not
	 * need to exist.
	 * That is why with "nio.Path" we encounter severe problems when working
	 * with relative files. Path.for("") will add the home dir - which we
	 * do not want. Path.getRealPath will throw an Exception if the file does
	 * not exist. So we stay on File for now!
	 * @param file
	 * @return
	 * @since 14.02.2012
	 */
	public static URL createURLfromFile(final File file)
	{
//		if (!file.exists())
//		{
//			final URL url = createURLfromFileString(file.getPath());
//			if (url!=null) return url;
//		}
		// fall through - so let's try this...
		try
		{
			return file.toURI().toURL();
		}
		catch (final MalformedURLException ex)
		{
		}
		return null;
	}
	/**
	 * We assume that the fileString parameter represents a local file location
	 * However, it is not said, that this fileString is existing. This is
	 * relevant for creating an absolute path for relative files.
	 * @since 03.12.2025 - was extracted from above
	 * @param fileString
	 * @return
	 */
	public static URL createURLfromFileString(final String fileString)
	{
		try
		{
			final StringBuilder b = new StringBuilder(fileString.replace('\\', '/'));
			if (b.length()>2 && b.charAt(0)=='/' && b.charAt(1)=='/') b.insert(0, "//");
			if (b.charAt(0)!='/') b.insert(0, "/");
			final URI uri = new URI("file", null, b.toString(), null);
			return uri.toURL();
		}
		catch (final URISyntaxException e)
		{
			// cannot happen...
		}
		catch (final MalformedURLException ex)
		{
			// should not happen ;)
		}
		return null;
	}
	/**
	 * We assume that urlLine is a valid URL and convert that into an URL
	 * object. If that does not work we will try to convert by assuming that
	 * it is a file location.
	 * @since 01.05.2011
	 * @param urlLine
	 * @return a URL in correct form
	 */
	public static URL createURLfromString(final String urlLine)
	{
		try
		{
			if (urlLine == null || urlLine.isEmpty()) return null;
			return URI.create(urlLine).toURL();
		}
		catch (final Exception ex)
		{
			return createURLfromFileString(urlLine);
		}
	}
	/**
	 * @since 22.07.2015
	 * @param url
	 * @return a decoded version of the URL - cannot be reversed to an URI
	 */
	public static String createStringFomURL(final URL url)
	{
		if (url==null) return EMPTY_STING;
		return createStringFromURLString(url.toExternalForm());
	}
	/**
	 * @since 22.07.2015
	 * @param url
	 * @return a decoded version of the URL type string
	 */
	public static String createStringFromURLString(final String url)
	{
		try
		{
			return URLDecoder.decode(url, CODING_UTF8);
		}
		catch (final UnsupportedEncodingException ex)
		{
			Log.error("Helpers::createStringRomURLString", ex);
		}
		return url;
	}
	/**
	 * @since 22.07.2015
	 * @param fileName
	 * @return
	 */
	public static String getFileNameFrom(final String fileName)
	{
		return fileName.substring(fileName.lastIndexOf('/') + 1);
	}
	/**
	 * @since 22.07.2015
	 * @param url
	 * @return
	 */
	public static String getFileNameFromURL(final URL url)
	{
		return getFileNameFrom(createStringFomURL(url));
	}
	/**
	 * @since 22.07.2015
	 * @param fileName
	 * @return
	 */
	public static String getExtensionFrom(final String fileName)
	{
		return fileName.substring(fileName.lastIndexOf('.')+1).toLowerCase();
	}
	/**
	 * @since 22.07.2015
	 * @param url
	 * @return
	 */
	public static String getExtensionFromURL(final URL url)
	{
		return getExtensionFrom(createStringFomURL(url));
	}
	/**
	 * @since 22.07.2015
	 * @param fileName
	 * @return
	 */
	public static String getPreceedingExtensionFrom(String fileName)
	{
		fileName = fileName.substring(fileName.lastIndexOf('\\')+1);
		fileName = fileName.substring(fileName.lastIndexOf('/')+1);
		final int dot = fileName.indexOf('.');
		if (dot>0)
			return fileName.substring(0, dot).toLowerCase();
		else
			return Helpers.EMPTY_STING;
	}
	/**
	 * @since 22.07.2015
	 * @param url
	 * @return
	 */
	public static String getPreceedingExtensionFromURL(final URL url)
	{
		return getPreceedingExtensionFrom(url.getPath());
	}
	/**
	 * replace illegal characters in a filename with "_"
	 * illegal characters :
	 * : \ / * ? | < >
	 *
	 * @param name
	 * @return
	 */
	public static String sanitizeFilename(final String name)
	{
		return name.replaceAll("[:\\\\/*?|<>]", "_");
	}
	/**
	 * @since 05.01.2018
	 * @param protocol
	 * @return
	 */
	public static boolean isHTTP(final String protocol)
	{
		return protocol.equalsIgnoreCase("http") || protocol.equalsIgnoreCase("https");
	}
	/**
	 * @since 05.01.2018
	 * @param url
	 * @return
	 */
	public static boolean isHTTP(final URL url)
	{
		return isHTTP(url.getProtocol());
	}
	/**
	 * @since 05.01.2018
	 * @param protocol
	 * @return
	 */
	public static boolean isFile(final String protocol)
	{
		return protocol.equalsIgnoreCase("file");
	}
	/**
	 * @since 05.01.2018
	 * @param url
	 * @return
	 */
	public static boolean isFile(final URL url)
	{
		return isFile(url.getProtocol());
	}
	/**
	 * @since 24.09.2026
	 * @param url
	 * @return
	 */
	public static long getFileModification(final URL url)
	{
		try
		{
			if (isFile(url))
			{
				Path path = Paths.get(url.toURI());
				return Files.getLastModifiedTime(path).toInstant().getEpochSecond();
			}
			else
			{
				HttpURLConnection connection = (HttpURLConnection) url.openConnection();
				connection.setRequestMethod("HEAD");
				return connection.getLastModified() / 1000L;
			}
		}
		catch (Exception ex)
		{
		}
		return -1;
	}
	/**
	 * @since 22.07.2015
	 * @param url
	 * @param stayLocal
	 * @return
	 */
	public static String createLocalFileStringFromURL(final URL url, final boolean stayLocal)
	{
		String suggestedPath = createStringFomURL(url);

		if (url!=null)
		{
			if (isFile(url))
			{
				try
				{
					suggestedPath = new File(url.toURI()).toString();
				}
				catch (final URISyntaxException ex)
				{
					Log.error("Helpers::createLocalFileStringFromURL", ex);
				}
			}
			else
			if (!isHTTP(url) && stayLocal)
			{
				try
				{
					suggestedPath = HOMEDIR + File.pathSeparator + getFileNameFromURL(url);
				}
				catch (final SecurityException ex)
				{
					Log.error("Helpers::createLocalFileStringFromURL", ex);
				}
			}
		}
		return suggestedPath;
	}
	/**
	 * @since 22.07.2015
	 * @param url
	 * @return
	 */
	public static boolean urlExists(final URL url)
	{
		if (url==null) return false;

		if (isFile(url))
		{
			try
			{
				final File f = new File(url.toURI());
				return f.exists();
			}
			catch (final Throwable ex)
			{
			}
			return false;
		}
		try
		{
			InputStream in = null;
			try
			{
				in = url.openStream();
			}
			catch (final Throwable ex)
			{
				return false;
			}
			finally
			{
				if (in!=null) try { in.close(); } catch (final Throwable e) { /*NOOP */}
			}
			return true;
		}
		catch (final Throwable ex)
		{
		}
		return false;
	}
	/**
	 * Checks first the File exists method - will try URL then
	 * @since 01.05.2011
	 * @param url
	 * @return
	 */
	public static boolean urlExists(final String url)
	{
		return urlExists(Helpers.createURLfromString(url));
	}
	/**
	 * Creates a relativized path that is relative to the given basepath.
	 * For instance:
	 * relToPath = C:\Path1\Path2
	 * Path = C:\Path1\Path3\FILE
	 * Return is "..\Path3\File"
	 * @since 05.01.2018
	 * @param basePathName
	 * @param inputFileName
	 * @return
	 */
	public static String createRelativePathForFile(final String basePathName, final String inputFileName)
	{
		try
		{
			final Path basePath = Paths.get(basePathName);
			final Path inputFilePath = Paths.get(inputFileName);
			return basePath.relativize(inputFilePath).toString();
		}
		catch (final Throwable ex)
		{
			return inputFileName;
		}
	}
	/**
	 * If the baseURL provided is not absolute this method will generate an absolute file path
	 * based on the inputFileName string
	 * This works only for protocol "file"!!
	 * THIS IS FOR PLAYLISTS ONLY! It expects a file name at the end of baseURL - and so does a "getParent()"
	 * @param baseURL the playlist file name with a full pathname
	 * @param fileName one filename of the list
	 * @return
	 * @since 23.03.2011
	 */
	public static URL createAbsolutePathForFile(final URL baseURL, final String inputFileName)
	{
		// If fileName is from a Windows/DOS System, replace separator plus create an URL from the path to encode URL specific (e.g. %20 for spaces)
		final URL fileURL = createURLfromString(inputFileName);
		// if this URL is not a type "file" URL, we cannot do anything and return that URL
		if (!isFile(fileURL)) return fileURL;
		try
		{
			// if the URL is already pointing at our file, we are finished
			if (Helpers.urlExists(fileURL))
				return fileURL;
			else
			{
				final String path = createLocalFileStringFromURL(baseURL, true);
				final Path basePath = Paths.get(path);
				final Path fileName = Paths.get(inputFileName);
				final String result = basePath.getParent().resolve(fileName).normalize().toString(); 
				return createURLfromString(result);

//				// get the path portion of the URL - this might lead to the same value of inputFileName (mostly it should)
//				String fileName = fileURL.toURI().getPath();
//				// and remove a possible trailing slash
//				if (fileName.charAt(0) == '/') fileName = fileName.substring(1);
//
//				// Get the path portion of the URL - and do (since Java 20) decode URL type entries (like %20 for spaces)!
//				final String path = baseURL.toURI().getPath();
//				
//				// a windows network drive is represented by "file:////servername/path..." - which is not a valid URI and the later "normalize" will delete those
//				final boolean isWindowsNetworkDrive = path.startsWith("//");
//
//				// now get rid of playlist file name
//				final int lastSlash = path.lastIndexOf('/');
//				final StringBuilder relPath = new StringBuilder(path.substring(0, lastSlash + 1));
//				
//				int iterations = 0;
//				
//				URL fullURL = new URI(baseURL.getProtocol(), null, baseURL.getHost(), baseURL.getPort(), ((new StringBuilder(relPath)).append(fileName)).toString(), null, null).toURL();
//				while (!urlExists(fullURL) && iterations<256)
//				{
//					relPath.append("../");
//					fullURL = new URI(baseURL.getProtocol(), null, baseURL.getHost(), baseURL.getPort(), ((new StringBuilder(relPath)).append(fileName)).toString(), null, null).toURL();
//					iterations++;
//				}
//				if (iterations<256)
//				{
//					try
//					{
//						final URI returnURL = fullURL.toURI().normalize();
//						if (isWindowsNetworkDrive) // normalize will delete the trailing "////" in front - so re-add those 
//							return new URI(returnURL.getScheme(), null, returnURL.getHost(), returnURL.getPort(), ((new StringBuilder("///")).append(returnURL.getPath())).toString(), null, null).toURL();
//						else
//							return returnURL.toURL();
//					}
//					catch (final URISyntaxException x)
//					{
//						Log.error("[createAbsolutePathForFile]", x);
//					}
//					// we failed :(, so just the fullURL
//					return fullURL;
//				}
//				else
//				{
//					Log.info("File not found: " + inputFileName + " in relation to " + baseURL);
//					return Helpers.createURLfromString(inputFileName);
//				}
			}
		}
		catch (final Throwable ex)
		{
			Log.error("[createAbsolutePathForFile]", ex);
		}
		Log.info("Illegal filename specification: " + inputFileName + " in playlist " + baseURL);
		return null;
	}
	/**
	 * Retrieves a java.io.File object via FileChooser
	 * @since 01.07.2006
	 * @param parent can be null. If not, the filechooser is centered to the component
	 * @param showDir can be null. Is the start directory to begin the search or a preselected file
	 * @param action a String for the "open File"-Button
	 * @param filter a FileChooserFilter
	 * @param acceptAllFiles show "All Files" or not
	 * @param type 0=load-mode 1=save-mode
	 * @param multiFileSelection true: multiple Files can be selected
	 * @return
	 * @since 23.03.2011
	 */
	public static FileChooserResult selectFileNameFor(final Component parent, final String showDir, final String action, final FileFilter[] filter, final boolean acceptAllFiles, final int type, final boolean multiFileSelection, final boolean directoryOnly)
	{
		String dir = (showDir==null)?HOMEDIR:showDir;
		// Try to work with URL - map "dir" to a local File
		try
		{
			final File f = new File(dir);
			//dir = f.getCanonicalPath(); // On windows this maps network drives to "\\SERVERNAME" - paths, what we do not want
			dir = f.getAbsolutePath();
		}
		catch (final Exception ex)
		{
			Log.error("Helpers::selectFileNameFor", ex);
		}

		final File theFile = new File(dir);
		File theDirectory = new File(dir);
	    while (theDirectory!=null && (!theDirectory.isDirectory() || !theDirectory.exists()))
	    {
	    	theDirectory = theDirectory.getParentFile();
	    }
	    final javax.swing.JFileChooser chooser = new javax.swing.JFileChooser(theDirectory);
	    if (filter!=null)
	    {
			chooser.setAcceptAllFileFilterUsed(false);
	    	for (int i=filter.length-1; i>=0; i--) // count downwards 'cause the last one is the default
	    		chooser.addChoosableFileFilter(filter[i]);
	    }
		chooser.setAcceptAllFileFilterUsed(acceptAllFiles);
	    if (!theFile.isDirectory()) chooser.setSelectedFile(theFile);
	    chooser.setApproveButtonText(action);
	    chooser.setMultiSelectionEnabled(multiFileSelection);
		chooser.setFileSelectionMode((directoryOnly)?JFileChooser.DIRECTORIES_ONLY:JFileChooser.FILES_ONLY);
	    final int result = (type==0)?chooser.showOpenDialog(parent):chooser.showSaveDialog(parent);

	    if (result==javax.swing.JFileChooser.APPROVE_OPTION)
	    {
	    	final File[] selectedFiles = (multiFileSelection)?chooser.getSelectedFiles(): new File[] { chooser.getSelectedFile() };
	    	return new FileChooserResult(chooser.getFileFilter(), selectedFiles);
	    }
	    else
	    	return null;
	}
	/**
	 * @since 05.01.2008
	 * @param location
	 * @return a string representing the point class
	 */
	public static String getStringFromPoint(final Point location)
	{
		return ((new StringBuilder()).append((int)location.getX()).append('x').append((int)location.getY())).toString();
	}
	/**
	 * @since 05.01.2008
	 * @param point
	 * @return a Point class from the string
	 */
	public static Point getPointFromString(final String point)
	{
		final int xIndex = point.indexOf('x');
		final String x = point.substring(0, xIndex);
		final String y = point.substring(xIndex+1);
		return new Point(Integer.parseInt(x), Integer.parseInt(y));
	}
	/**
	 * @since 05.01.2008
	 * @param location
	 * @return a string representing the point class
	 */
	public static String getStringFromDimension(final Dimension dimension)
	{
		return ((new StringBuilder()).append((int)dimension.getWidth()).append('x').append((int)dimension.getHeight())).toString();
	}
	/**
	 * @since 05.01.2008
	 * @param point
	 * @return a Point class from the string
	 */
	public static Dimension getDimensionFromString(final String dimension)
	{
		final int xIndex = dimension.indexOf('x');
		final String width = dimension.substring(0, xIndex);
		final String height = dimension.substring(xIndex+1);
		return new Dimension(Integer.parseInt(width), Integer.parseInt(height));
	}
	/**
	 * @since 12.07.2009
	 * @param insets
	 * @return
	 */
	public static Insets getInsetsFromString(final String insets)
	{
		final StringTokenizer tok = new StringTokenizer(insets, ",");
		final int left = Integer.parseInt(tok.nextToken().trim());
		final int top = Integer.parseInt(tok.nextToken().trim());
		final int right = Integer.parseInt(tok.nextToken().trim());
		final int bottom = Integer.parseInt(tok.nextToken().trim());
		return new Insets(top, left, bottom, right);
	}
	/**
	 * @since 12.07.2009
	 * @param color
	 * @return
	 */
	public static Color getColorFromString(final String color)
	{
		final StringTokenizer tok = new StringTokenizer(color, ",");
		final int r = Integer.parseInt(tok.nextToken().trim());
		final int g = Integer.parseInt(tok.nextToken().trim());
		final int b = Integer.parseInt(tok.nextToken().trim());
		return new Color(r,g,b);
	}
	/**
	 * Convert from decimalValue to DeciBel
	 * @since 14.01.2012
	 * @param dbValue
	 * @return
	 */
	public static double getDecimalValueFrom(final double dbValue)
	{
		return Math.pow(10, dbValue / 20.0d);
	}
	/**
	 * convert from DeciBel to decimalValue
	 * @since 14.01.2012
	 * @param decimalValue
	 * @return
	 */
	public static double getDBValueFrom(final double decimalValue)
	{
		return Math.log10(decimalValue)*20.0d;
	}
	/**
	 * @since 06.02.2011
	 * @param millis
	 * @return
	 */
	public static String getTimeStringFromMilliseconds(final long millis)
	{
		final int sec = (int)((millis/1000L)%60L);
		final int min = (int)(millis/60000L);
		final StringBuilder sb = new StringBuilder();
		if (min<10) sb.append(' ');
		sb.append(min).append(':');
		if (sec<10) sb.append('0');
		sb.append(sec);
		return sb.toString();
	}
	/**
	 * @since 03.04.2011
	 * @param timeString
	 * @return
	 */
	public static long getMillisecondsFromTimeString(final String timeString)
	{
		final int minIndex = timeString.indexOf(':');
		final int min = Integer.parseInt(timeString.substring(0, minIndex).trim());
		final String secString = timeString.substring(minIndex + 1);
		int secIndex = secString.indexOf(':');
		if (secIndex == -1) secIndex = secString.length();
		final int sec = Integer.parseInt(secString.substring(0, secIndex).trim());
		return (min*60+sec) * 1000L;
	}
	/**
	 * Prints the info about all installed and available audio lines
	 * @since 09.07.2006
	 */
	private static String AudioInfos = null;
	public static String getAudioInfos()
	{
		if (AudioInfos ==null)
		{
			final StringBuilder result = (new StringBuilder("Running on ")).append(System.getProperty("os.arch"));
			result.append("\nMixerInfo:\n");
			final Mixer.Info[] mixerInfo = AudioSystem.getMixerInfo();
			for (final Info element : mixerInfo)
			{
				result.append("MixerInfo: ").append(element).append('\n');
				final Mixer mixer = AudioSystem.getMixer(element);
				result.append("Mixer: ").append(mixer).append('\n');
				result.append("Devices for recording:\n");
				final Line.Info[] targetLineInfos = mixer.getTargetLineInfo();
				if (targetLineInfos.length==0)
					result.append("\tNONE\n");
				else
				{
					for (int j = 0; j < targetLineInfos.length; j++)
					{
						result.append("\tTargetline(").append(j).append("): ").append(targetLineInfos[j]).append('\n');
						if (targetLineInfos[j] instanceof DataLine.Info)
						{
							final AudioFormat audioFormats[] = ((DataLine.Info) targetLineInfos[j]).getFormats();
							for (int u = 0; u < audioFormats.length; u++)
							{
								result.append("\t\tAudioformat(").append(u).append("): ").append(audioFormats[u]);
								final DataLine.Info info = new DataLine.Info(TargetDataLine.class, audioFormats[u]);
								if (!AudioSystem.isLineSupported(info))
								{
									result.append(" --> NOT supported.\n");
								}
								else
								{
									result.append(" --> supported.\n");
								}
							}
						}
					}
				}
				result.append("\nDevices for sound output:\n");
				final Line.Info[] sourceLineInfos = mixer.getSourceLineInfo();
				if (sourceLineInfos.length==0)
					result.append("\tNONE\n");
				else
				{
					for (int j = 0; j < sourceLineInfos.length; j++)
					{
						result.append("\tSourceline(").append(j).append("): ").append(sourceLineInfos[j]).append('\n');
						if (sourceLineInfos[j] instanceof DataLine.Info)
						{
							final AudioFormat audioFormats[] = ((DataLine.Info) sourceLineInfos[j]).getFormats();
							for (int u = 0; u < audioFormats.length; u++)
							{
								result.append("\t\tAudioformat(").append(u).append("): ").append(audioFormats[u]);
								final DataLine.Info info = new DataLine.Info(SourceDataLine.class, audioFormats[u]);
								if (!AudioSystem.isLineSupported(info))
								{
									result.append(" --> NOT supported.\n");
								}
								else
								{
									result.append(" --> supported.\n");
								}
							}
						}
					}
				}
				result.append("---------------------------------------------------------------------\n");
			}
			AudioInfos = result.toString();
		}
		return AudioInfos;
	}
	/**
	 * @since 24.10.2010
	 * @return
	 */
	public static MidiDevice.Info[] getMidiOutDevices()
	{
		final ArrayList<MidiDevice.Info> midiOuts = new ArrayList<>();
		final MidiDevice.Info[] infos = MidiSystem.getMidiDeviceInfo();
		for (final MidiDevice.Info element : infos)
		{
			try
			{
				final MidiDevice device = MidiSystem.getMidiDevice(element);
				if (device.getMaxReceivers() != 0) midiOuts.add(element);
			}
			catch (final MidiUnavailableException e)
			{
			}
		}
		final MidiDevice.Info[] result = new MidiDevice.Info[midiOuts.size()];
		midiOuts.toArray(result);
		return result;
	}
	/**
	 * @since 27.11.2010
	 * @return
	 */
	public static javax.sound.sampled.Mixer.Info[] getInputMixerNames()
	{
		final ArrayList<javax.sound.sampled.Mixer.Info> mixers = new ArrayList<>();
		final javax.sound.sampled.Mixer.Info[] mixerInfos = AudioSystem.getMixerInfo();
		final Line.Info lineInfo = new Line.Info(TargetDataLine.class);
		for (final javax.sound.sampled.Mixer.Info element : mixerInfos)
		{
			final javax.sound.sampled.Mixer mixer = AudioSystem.getMixer(element);
			if (mixer.isLineSupported(lineInfo))
			{
				mixers.add(element);
			}
		}
		return mixers.toArray(new javax.sound.sampled.Mixer.Info[mixers.size()]);
	}
	/**
	 * Registers all Classes that should not load during playback
	 * This is also for registering all supported "plugin" loaders at the factory
	 * @since 26.12.2007
	 */
	public static void registerAllClasses()
	{
		// Just load these in advance
		try { Class.forName("de.quippy.javamod.system.Log");		} catch (final ClassNotFoundException ex) { Log.error("JavaModMainBase: a class moved!", ex); }
		try { Class.forName("de.quippy.javamod.system.Helpers");	} catch (final ClassNotFoundException ex) { Log.error("JavaModMainBase: a class moved!", ex); }

		// Interpolation Routines - doing pre-calculations through class loading
		try { Class.forName("de.quippy.javamod.multimedia.mod.mixer.interpolation.CubicSpline");	} catch (final ClassNotFoundException ex) { Log.error("JavaModMainBase: a class moved!", ex); }
		try { Class.forName("de.quippy.javamod.multimedia.mod.mixer.interpolation.Kaiser");  		} catch (final ClassNotFoundException ex) { Log.error("JavaModMainBase: a class moved!", ex); }
		try { Class.forName("de.quippy.javamod.multimedia.mod.mixer.interpolation.WindowedFIR");	} catch (final ClassNotFoundException ex) { Log.error("JavaModMainBase: a class moved!", ex); }
		try { Class.forName("de.quippy.javamod.multimedia.mod.mixer.interpolation.Paula");			} catch (final ClassNotFoundException ex) { Log.error("JavaModMainBase: a class moved!", ex); }

		// The following are essential for registration at the ModuleFactory
		try { Class.forName("de.quippy.javamod.multimedia.mod.loader.tracker.ProTrackerMod");		} catch (final ClassNotFoundException ex) { Log.error("JavaModMainBase: a class moved!", ex); }
		try { Class.forName("de.quippy.javamod.multimedia.mod.loader.tracker.XMMod");				} catch (final ClassNotFoundException ex) { Log.error("JavaModMainBase: a class moved!", ex); }
		try { Class.forName("de.quippy.javamod.multimedia.mod.loader.tracker.ScreamTrackerOldMod");	} catch (final ClassNotFoundException ex) { Log.error("JavaModMainBase: a class moved!", ex); }
		try { Class.forName("de.quippy.javamod.multimedia.mod.loader.tracker.ScreamTrackerSTXMod");	} catch (final ClassNotFoundException ex) { Log.error("JavaModMainBase: a class moved!", ex); }
		try { Class.forName("de.quippy.javamod.multimedia.mod.loader.tracker.ScreamTrackerMod");	} catch (final ClassNotFoundException ex) { Log.error("JavaModMainBase: a class moved!", ex); }
		try { Class.forName("de.quippy.javamod.multimedia.mod.loader.tracker.ImpulseTrackerMod");	} catch (final ClassNotFoundException ex) { Log.error("JavaModMainBase: a class moved!", ex); }
		try { Class.forName("de.quippy.javamod.multimedia.mod.loader.tracker.FarandoleTrackerMod");	} catch (final ClassNotFoundException ex) { Log.error("JavaModMainBase: a class moved!", ex); }
		try { Class.forName("de.quippy.javamod.multimedia.mod.loader.tracker.MultiTrackerMod");		} catch (final ClassNotFoundException ex) { Log.error("JavaModMainBase: a class moved!", ex); }

		// The following are essential for registration at the MultimediaContainerManager
		// ModContainer uses the ModFactory!!
		try { Class.forName("de.quippy.javamod.multimedia.mod.ModContainer");	} catch (final ClassNotFoundException ex) { Log.info("No MOD file support!"); }
		try { Class.forName("de.quippy.javamod.multimedia.wav.WavContainer");	} catch (final ClassNotFoundException ex) { Log.info("No WAV file support!"); }
		try { Class.forName("de.quippy.javamod.multimedia.mp3.MP3Container");	} catch (final ClassNotFoundException ex) { Log.info("No MP3 file support!"); }
		try { Class.forName("de.quippy.javamod.multimedia.ogg.OGGContainer");	} catch (final ClassNotFoundException ex) { Log.info("No OGG file support!"); }
		try { Class.forName("de.quippy.javamod.multimedia.ape.APEContainer");	} catch (final ClassNotFoundException ex) { Log.info("No APE file support!"); }
		try { Class.forName("de.quippy.javamod.multimedia.flac.FLACContainer");	} catch (final ClassNotFoundException ex) { Log.info("No FLAC file support!"); }
		try { Class.forName("de.quippy.javamod.multimedia.midi.MidiContainer");	} catch (final ClassNotFoundException ex) { Log.info("No MIDI file support!"); }
		try { Class.forName("de.quippy.javamod.multimedia.opl3.OPL3Container");	} catch (final ClassNotFoundException ex) { Log.info("No OPL file support!"); }

		// SID and SID WAVE Loading
		try { Class.forName("de.quippy.javamod.multimedia.sid.SIDContainer");	} catch (final ClassNotFoundException ex) { Log.info("No SID file support!"); }
		try { Class.forName("de.quippy.sidplay.resid_builder.resid.Wave");		} catch (final ClassNotFoundException ex) { Log.info("No SID WAVE support!"); }
	}
	/**
	 * Opens a txt-File on the server containing the current populated
	 * Version.
	 * Compare to Helpers.VERSION
	 * @since 19.10.2008
	 * @return Null, if check fails, or the current Version populated
	 */
	public static String getCurrentServerVersion()
	{
		BufferedReader reader = null;
		try
		{
			final URL version_url = createURLfromString(Helpers.VERSION_URL);
			reader = new BufferedReader(new InputStreamReader(version_url.openStream(), Helpers.CODING_UTF8));
			final String version = reader.readLine();
			reader.close();
			reader = null;
			return version;
		}
		catch (final Throwable ex)
		{
			/* NOOP */
		}
		finally
		{
			if (reader!=null) try { reader.close(); } catch (final Exception ex) { /* Log.error("IGNORED", ex); */ }
		}
		return null;
	}
	/**
	 * Compares two version strings
	 * @since 16.01.2010
	 * @param v1
	 * @param v2
	 * @return v1&gt;v2: 1; v1==v2: 0; v1&lt;v2: -1
	 */
	public static int compareVersions(String v1, String v2)
	{
		if (v1==null || v2==null) return 0;

		if (v1.startsWith("V")) v1 = v1.substring(1);
		final StringTokenizer t1 = new StringTokenizer(v1, ".");
		if (v2.startsWith("V")) v2 = v2.substring(1);
		final StringTokenizer t2 = new StringTokenizer(v2, ".");
		while (t1.hasMoreTokens() && t2.hasMoreTokens())
		{
			final int subV1 = Integer.parseInt(t1.nextToken());
			final int subV2 = Integer.parseInt(t2.nextToken());
			if (subV1 < subV2) return -1;
			if (subV1 > subV2) return 1;
		}
		if (t1.hasMoreTokens() && !t2.hasMoreTokens()) return 1;
		if (!t1.hasMoreTokens() && t2.hasMoreTokens()) return -1;
		return 0;
	}
	/**
	 * @since 19.10.2008
	 * @param destination
	 * @param bar A JProgressBar or null
	 * @return
	 */
	public static int downloadJavaMod(final File destination, final ProgressDialog bar)
	{
		try
		{
			final URL javamod_url = createURLfromString(JAVAMOD_URL);
			return copyFromURL(javamod_url, destination, bar);
		}
		catch (final Throwable ex)
		{
			Log.error("CheckForUpdate failed", ex);
		}
		return -1;
	}
	/**
	 * @since 22.04.2012
	 * @param destination
	 * @param fromURL
	 */
	public static int copyFromURL(final URL fromURL, final File destination, final ProgressDialog bar)
	{
    	int copied = 0;
		InputStream in = null;
    	OutputStream out = null;
    	try
    	{
			if (destination.createNewFile())
			{
				final URLConnection conn = fromURL.openConnection();
				if (bar!=null)
				{
					bar.setDetailMinimum(0);
					bar.setDetailMaximum(conn.getContentLength());
				}
				in = new BufferedInputStream(conn.getInputStream());
	    		out = new BufferedOutputStream(new FileOutputStream(destination));
	    		final byte[] input = new byte[8192];
	    		int len;
	    		while ((len = in.read(input, 0, 8192))!=-1)
	    		{
	    			out.write(input, 0, len);
					copied += len;
					if (bar!=null) bar.setDetailValue(copied);
	    		}
	    		out.flush();
			}
    	}
    	catch (final Throwable ex)
    	{
			Log.error("CopyFromURL failed", ex);
    	}
    	finally
    	{
    		if (in!=null) try { in.close(); } catch (final IOException ex) { /*NOOP*/ }
    		if (out!=null) try { out.close(); } catch (final IOException ex) { /*NOOP*/ }
    	}
    	return copied;
	}
	public static int limit(final int value, final int minValue, final int maxValue)
	{
		return (value>maxValue)?maxValue:((value>minValue)?minValue:value);
	}
	public static int limitMax(final int value, final int maxValue)
	{
		return (value>maxValue)?maxValue:value;
	}
	public static long limit(final long value, final long minValue, final long maxValue)
	{
		return (value>maxValue)?maxValue:((value>minValue)?minValue:value);
	}
	public static long limitMax(final long value, final long maxValue)
	{
		return (value>maxValue)?maxValue:value;
	}
}
