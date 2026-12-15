package com.intellij.plugins.haxe.profiler.bridge.chart;

import consulo.platform.base.icon.PlatformIconGroup;
import consulo.ui.image.Image;
import com.intellij.plugins.haxe.HaxeProfilerBundle;
import consulo.ui.ex.awt.OnePixelSplitter;
import consulo.ui.ex.awt.JBLabel;
import consulo.ui.ex.awt.JBUI;
import consulo.ui.ex.awt.BorderLayoutPanel;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JComponent;

/**
 * Collapses the details pane into a thin strip at the right edge, freeing
 * the width for the chart; the strip's chevron brings it back. The choice
 * persists with the view settings, and the expanded width survives a
 * collapse/expand round trip.
 */
final class HaxeChartDetailsCollapse {
  private final OnePixelSplitter splitter;
  private final HaxeChartViewSettings settings;
  private final JComponent expandedPane;
  private final JComponent collapsedStrip;
  private float expandedProportion;

  HaxeChartDetailsCollapse(OnePixelSplitter splitter, HaxeChartDetailsPanel details, HaxeChartViewSettings settings) {
    this.splitter = splitter;
    this.settings = settings;
    expandedProportion = splitter.getProportion();
    expandedPane = paneWithCollapseButton(details);
    collapsedStrip = strip();
    if (settings.isDetailsCollapsed()) {
      splitter.setSecondComponent(collapsedStrip);
      splitter.setProportion(1f);
    }
    else {
      splitter.setSecondComponent(expandedPane);
    }
  }

  private JComponent paneWithCollapseButton(HaxeChartDetailsPanel details) {
    BorderLayoutPanel bar = new BorderLayoutPanel();
    bar.addToRight(inplaceButton(HaxeProfilerBundle.message("haxe.profiler.callchart.details.collapse"),
                                 PlatformIconGroup.generalArrowright(), this::collapse));
    BorderLayoutPanel pane = new BorderLayoutPanel();
    pane.addToTop(bar);
    pane.addToCenter(details);
    return pane;
  }

  private JComponent strip() {
    BorderLayoutPanel strip = new BorderLayoutPanel() {
      @Override
      public Dimension getMinimumSize() {
        return new Dimension(JBUI.scale(24), 0);
      }
    };
    strip.addToTop(inplaceButton(HaxeProfilerBundle.message("haxe.profiler.callchart.details.expand"),
                                 PlatformIconGroup.generalArrowleft(), this::expand));
    return strip;
  }

  /** Consulo: the platform's InplaceButton is internal API; a clickable icon label does its job. */
  private static JComponent inplaceButton(String tooltip, Image icon, Runnable action) {
    JBLabel button = new JBLabel(icon);
    button.setToolTipText(tooltip);
    button.setBorder(JBUI.Borders.empty(2));
    button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    button.addMouseListener(new MouseAdapter() {
      @Override
      public void mouseClicked(MouseEvent event) {
        action.run();
      }
    });
    return button;
  }

  private void collapse() {
    expandedProportion = splitter.getProportion();
    splitter.setSecondComponent(collapsedStrip);
    splitter.setProportion(1f);
    settings.setDetailsCollapsed(true);
  }

  private void expand() {
    splitter.setSecondComponent(expandedPane);
    splitter.setProportion(expandedProportion);
    settings.setDetailsCollapsed(false);
  }
}
