/*
 * @(#) MP3Mixer.java
 *
 * Created on 17.10.2007 by Daniel Becker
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
package de.quippy.javamod.multimedia.mp3;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

import javax.sound.sampled.AudioFormat;

import de.quippy.javamod.io.FileOrPackedInputStream;
import de.quippy.javamod.io.HttpResource;
import de.quippy.javamod.mixer.BasicMixer;
import de.quippy.javamod.multimedia.mp3.streaming.IcyInputStream;
import de.quippy.javamod.multimedia.mp3.streaming.TagParseListener;
import de.quippy.javamod.system.Helpers;
import de.quippy.javamod.system.Log;
import de.quippy.mp3.decoder.Bitstream;
import de.quippy.mp3.decoder.BitstreamException;
import de.quippy.mp3.decoder.Decoder;
import de.quippy.mp3.decoder.Header;
import de.quippy.mp3.decoder.SampleBuffer;

/**
 * @author Daniel Becker
 * @since 17.10.2007
 */
public class MP3Mixer extends BasicMixer
{
	private byte[] output;

	private HttpResource httpResource;
	private InputStream inputStream;
	private Bitstream bitStream;
	private Decoder	decoder;

	private final URL mp3FileUrl;

	private TagParseListener tagParseListener;

	private long played_ms;
	private long samplesWritten;
	private AudioFormat audioFormat;

	private Boolean isStreaming;
	
	// There is a X-Loudness tag in ICY streams - however, is that information or something to handle? No documentation found!
	private static final double TARGET_GAIN= -14.0d;
	private static final int PRECISION_BITS = 16;
	private static final int PRECISION = 1<<PRECISION_BITS;
	private int gain = PRECISION;

	/**
	 * Constructor for MP3Mixer
	 */
	public MP3Mixer(final URL mp3FileUrl)
	{
		super();
		this.mp3FileUrl = mp3FileUrl;
	}
	private InputStream createHttpRessource(final URL mp3FileUrl) throws IOException
	{
		InputStream result = null;
		if (httpResource!=null) httpResource.close();
		httpResource = new HttpResource(mp3FileUrl);
		httpResource.setUser_agent(Helpers.USER_AGENT);
		httpResource.setAccept_charset(Helpers.CODING_ICY);
		final Map<String, String> additionalHeaders = new HashMap<>();
		additionalHeaders.put("Ultravox-transport-type", "TCP");
		additionalHeaders.put("Icy-MetaData", "1");
		result = httpResource.getResource(additionalHeaders, true);
		if (!httpResource.isOK()) result = null;
		return result;
	}
	private void initialize()
	{
		try
		{
			closeAllInputStreams();

			if (!isStreaming())
			{
				inputStream = new FileOrPackedInputStream(mp3FileUrl);
			}
			else
			{
				final InputStream httpInputStream = createHttpRessource(mp3FileUrl);
				if (httpInputStream!=null)
					inputStream = new IcyInputStream(new BufferedInputStream(httpInputStream), tagParseListener, httpResource.getResourceHeaders());
			}
			if (inputStream==null) throw new IOException("File not found: " + mp3FileUrl);
			this.bitStream = new Bitstream(inputStream);
			this.decoder = new Decoder();
			this.played_ms = 0;
			this.samplesWritten = 0;
			// Setting the AudioFormat is only possible during
			// playback so it is done in startPlayBack
		}
		catch (final Exception ex)
		{
			if (inputStream!=null) try { inputStream.close(); inputStream = null; } catch (final IOException e) { /* Log.error("IGNORED", ex); */ }
			Log.error("[MP3Mixer]", ex);
		}
	}
	/**
	 * @since 10.04.2010
	 * @return
	 */
	private boolean isStreaming()
	{
		if (isStreaming==null)
		{
			if (Helpers.isFile(mp3FileUrl))
				isStreaming = Boolean.FALSE;
			else
			{
				if (Helpers.isHTTP(mp3FileUrl))
				{
					isStreaming = Boolean.TRUE;
//					try
//					{
//						InputStream inputStream = createHttpRessource(mp3FileUrl);
//						if (inputStream!=null)
//						{
//							inputStream.close();
//							return (isStreaming = Boolean.TRUE).booleanValue();
//						}
//					}
//					catch (Throwable ex)
//					{
//						Log.error("[MP3Mixer::isStreamaing]", ex);
//					}
				}
				else
					isStreaming = Boolean.FALSE;
			}
		}
		return isStreaming.booleanValue();
	}
	/**
	 * @since 27.12.2008
	 * @param tagParseListener
	 */
	public void setTagParserListener(final TagParseListener tagParseListener)
	{
		this.tagParseListener = tagParseListener;
	}
	/**
	 * @since 03.12.2024
	 * @param loudness
	 */
	public void setLoudness(final double newLoudness)
	{
		gain = (int)(Math.pow(10.0d, (TARGET_GAIN - newLoudness) / 20.0d) * PRECISION);
	}
	/**
	 *
	 * @see de.quippy.javamod.mixer.Mixer#isSeekSupported()
	 */
	@Override
	public boolean isSeekSupported()
	{
		return !isStreaming();
	}
	/**
	 *
	 * @see de.quippy.javamod.mixer.Mixer#getMillisecondPosition()
	 */
	@Override
	public long getMillisecondPosition()
	{
		if (!isStreaming())
			return played_ms;
		else
			return 0;
	}
	/**
	 *
	 * @see de.quippy.javamod.mixer.Mixer#getLengthInMilliseconds()
	 */
	@Override
	public long getLengthInMilliseconds()
	{
		if (!isStreaming())
		{
			try
			{
				initialize();
				final Header h = bitStream.readFrame();
				if (h!=null)
					return (long)(h.total_ms(inputStream.available()) + 0.5);
			}
			catch (final Throwable ex)
			{
				//Log.error("IGNORED", ex);
			}
		}
		return 0;
	}
	/**
	 * Close all input resources
	 * @since 03.10.2016
	 */
	private void closeAllInputStreams()
	{
		if (bitStream!=null) try { bitStream.close(); bitStream = null; } catch (final BitstreamException ex) { /* Log.error("IGNORED", ex); */ }
		if (inputStream!=null) try { inputStream.close(); inputStream = null; } catch (final IOException ex) { /* Log.error("IGNORED", ex); */ }
		if (httpResource!=null) try { httpResource.close(); httpResource = null; } catch (final IOException ex) { /* Log.error("IGNORED", ex); */ }
		isStreaming = null;
	}
	/**
	 * @param milliseconds
	 * @see de.quippy.javamod.mixer.BasicMixer#seek(long)
	 * @since 13.02.2012
	 */
	@Override
	protected void seek(final long milliseconds)
	{
		try
		{
			if (!isStreaming())
			{
				if (played_ms>milliseconds)
				{
					closeAllInputStreams();

					inputStream = new FileOrPackedInputStream(mp3FileUrl);
					bitStream = new Bitstream(inputStream);
					this.decoder = new Decoder();
					played_ms = 0;
					samplesWritten = 0;
				}

				float f_played_ms = played_ms;
				while (f_played_ms < milliseconds)
				{
					final Header h = bitStream.readFrame();
					if (h==null) break;
					f_played_ms += h.ms_per_frame();
					decoder.decodeReservoir(h, bitStream);
					bitStream.closeFrame();
				}
				played_ms = (int)(f_played_ms + 0.5);
				samplesWritten = (long)(played_ms * (float)decoder.getOutputFrequency() / 1000.0);
			}
		}
		catch (final Throwable ex)
		{
			Log.error("[MP3Mixer]", ex);
		}
	}
	/**
	 * @return
	 * @see de.quippy.javamod.mixer.Mixer#getChannelCount()
	 */
	@Override
	public int getChannelCount()
	{
		if (decoder != null)
		{
			return decoder.getOutputChannels();
		}
		return 0;
	}
	/**
	 * @return
	 * @see de.quippy.javamod.mixer.Mixer#getCurrentKBperSecond()
	 */
	@Override
	public int getCurrentKBperSecond()
	{
		if (bitStream!=null)
		{
			final Header h = bitStream.getHeader();
			if (h!=null) return h.bitrate_instant()/1000;
		}
		return 0;
	}
	/**
	 * @return
	 * @see de.quippy.javamod.mixer.Mixer#getCurrentSampleRate()
	 */
	@Override
	public int getCurrentSampleRate()
	{
		if (decoder!=null)
			return decoder.getOutputFrequency();
		else
			return 0;
	}
	/**
	 * @since 30.03.2010
	 * @param length
	 * @return
	 */
	private byte[] getOutputBuffer(final int length)
	{
		if (output==null || output.length<length)
			output = new byte[length];
		return output;
	}
	/**
	 *
	 * @see de.quippy.javamod.mixer.Mixer#startPlayback()
	 */
	@Override
	public void startPlayback()
	{
		initialize();
		if (bitStream == null) return; // something went wrong...

		setIsPlaying();

		try
		{
			boolean isFirstFrame = true;
			Header h = null;
			int channels = -1;
			int encoderDelay = -1;
			int encoderPadding = -1;
			byte[] paddingBuffer = null;
			int paddingBufferLength = 0;

			do
			{
				h = bitStream.readFrame();
				if (h != null)
				{
					final SampleBuffer output = (SampleBuffer) decoder.decodeFrame(h, bitStream);
					bitStream.closeFrame();

					if (isFirstFrame)
					{
						isFirstFrame = false;

						// At this point we know our AudioFormat
						audioFormat = new AudioFormat(decoder.getOutputFrequency(), 16, channels = decoder.getOutputChannels(), true, false);
						setAudioFormat(audioFormat);
						openAudioDevice();
						if (!isInitialized()) return;

						// LAME values in first frame of MP3
						if (h.hasLAMEheader())
						{
							// LAME provides it's own header.
							encoderDelay = h.getEncoderDelay(); // cut away from start of song
							if (encoderDelay >= 0) encoderDelay += Decoder.MP3_DECODER_DELAY;
							encoderPadding = h.getEncoderPadding(); // cut away from end of song
							if (encoderPadding >= 0)
							{
								encoderPadding = Math.max(0, encoderPadding - Decoder.MP3_DECODER_DELAY);
								// prepare buffer of "throw away data" for end of stream - if data is obsolete
								if (encoderPadding > 0) paddingBuffer = new byte[(encoderPadding * channels) << 1];
							}
						}
						if (getSeekPosition() > 0)
						{
							seek(getSeekPosition());
							continue;
						}
						else
						if (h.vbr()) // The Xing/LAME header occupies a real, valid MPEG frame at the start of the stream. It contains no music; decoding it yields a frame of noise-adjacent output.
						{
							continue;
						}
					}

					final long samplesToWrite = hasStopPosition() ? getSamplesToWriteLeft() * getChannelCount() : -1;

					final short[] samples = output.getBuffer();
					int origLen = output.getBufferLength();
					// find out, if all decoded samples are to write
					if (samplesToWrite > 0 && origLen > samplesToWrite) origLen = (int) samplesToWrite;

					int pos = 0;

					// Skip encoderDelay - padding at start of stream
					if (encoderDelay > 0 && origLen > 0)
					{
						final int samplesToSkip = encoderDelay * channels;
						if (samplesToSkip > origLen) // skip rest again next round
						{
							encoderDelay -= origLen / channels;
							origLen = 0;
						}
						else
						{
							encoderDelay = 0;
							pos += samplesToSkip;
							origLen -= samplesToSkip;
						}
					}

					if (origLen > 0)
					{
						// Convert current frame to byte buffer
						final int len = origLen << 1;
						final byte[] b = getOutputBuffer(len);
						int idx = 0;

						while (origLen > 0)
						{
							short s = samples[pos++];

							int sample = (int)(((long)s * gain) / PRECISION);
							sample = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, sample));
							s = (short) sample;

							b[idx++] = (byte) (s & 0xFF);
							b[idx++] = (byte) ((s >> 8) & 0xFF);
							origLen--;
						}

						// Handle encoder padding: keep the last padding bytes
						if (paddingBuffer != null)
						{
							final int paddingLength = paddingBuffer.length;
							final int combinedLength = paddingBufferLength + idx;
							final int writeLength = Math.max(0, combinedLength - paddingLength);

							// Write old padding data first
							final int fromPadding = Math.min(writeLength, paddingBufferLength);
							if (fromPadding > 0)
							{
								writeSampleDataToLine(paddingBuffer, 0, fromPadding);
								samplesWritten += (fromPadding >> 1) / (long) channels;
							}

							// Write new frame data if necessary
							final int fromCurrent = writeLength - fromPadding;
							if (fromCurrent > 0)
							{
								writeSampleDataToLine(b, 0, fromCurrent);
								samplesWritten += (fromCurrent >> 1) / (long) channels;
							}

							played_ms = samplesWritten * 1000L / decoder.getOutputFrequency();

							// Build new padding buffer from the remaining old and new data
							final int remainingOld = paddingBufferLength - fromPadding;
							if (remainingOld > 0) System.arraycopy(paddingBuffer, fromPadding, paddingBuffer, 0, remainingOld);
							final int remainingNew = idx - fromCurrent;
							if (remainingNew > 0) System.arraycopy(b, fromCurrent, paddingBuffer, remainingOld, remainingNew);
							paddingBufferLength = remainingOld + remainingNew;
						}
						else if (idx > 0)
						{
							writeSampleDataToLine(b, 0, idx);
							samplesWritten += (idx >> 1) / (long) channels;
							played_ms = samplesWritten * 1000L / decoder.getOutputFrequency();
						}
					}
				}

				if (stopPositionIsReached()) setIsStopping();

				if (isStopping())
				{
					setIsStopped();
					break;
				}
				if (isPausing())
				{
					setIsPaused();
					while (isPaused())
					{
						try
						{
							Thread.sleep(10L);
						}
						catch (final InterruptedException ex) { /* noop */ }
					}
				}
				if (isInSeeking())
				{
					setIsSeeking();
					while (isInSeeking())
					{
						try
						{
							Thread.sleep(10L);
						}
						catch (final InterruptedException ex) { /* noop */ }
					}
				}
			}
			while (h != null);
			if (h == null) setHasFinished(); // piece finished
		}
		catch (final Throwable ex)
		{
			throw new RuntimeException(ex);
		}
		finally
		{
			setIsStopped();
			closeAudioDevice();
			closeAllInputStreams();
		}
	}
}
