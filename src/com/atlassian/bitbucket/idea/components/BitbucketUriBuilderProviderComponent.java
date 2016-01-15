package com.atlassian.bitbucket.idea.components;

import com.atlassian.bitbucket.idea.BitbucketRemoteInfo;
import com.atlassian.bitbucket.idea.BitbucketUriBuilder;
import com.atlassian.bitbucket.idea.Constants;
import com.atlassian.bitbucket.idea.vcs.GitRepositoriesAnalyzer;
import com.atlassian.bitbucket.idea.vcs.HgRepositoriesAnalyzer;
import com.google.common.base.Predicates;
import com.google.common.collect.Maps;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.intellij.openapi.components.AbstractProjectComponent;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vcs.ProjectLevelVcsManager;
import com.intellij.openapi.vcs.VcsListener;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.util.messages.MessageBus;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

public class BitbucketUriBuilderProviderComponent extends AbstractProjectComponent
        implements BitbucketUriBuilderProvider, VcsListener {
    private static final int DISCOVERY_DELAY_MINUTES = 10;

    private static final Logger log = Logger.getInstance(Constants.LOGGER_NAME);

    private final ScheduledExecutorService bitbucketRemoteDiscoveryService;
    private final AtomicReference<Map<VirtualFile, BitbucketUriBuilder>> buildersRef;
    private final BitbucketRemoteDiscoveryTask discoveryTask;
    private final ProjectLevelVcsManager vcsManager;

    private ScheduledFuture<?> discoveryHandle;

    protected BitbucketUriBuilderProviderComponent(Project project) {
        super(project);
        this.bitbucketRemoteDiscoveryService = Executors.newSingleThreadScheduledExecutor(
                new ThreadFactoryBuilder()
                        .setNameFormat("bitbucket-reference-plugin-remote-discoverer-%d")
                        .setDaemon(true)
                        .build()
        );
        this.buildersRef = new AtomicReference<Map<VirtualFile, BitbucketUriBuilder>>(Collections.<VirtualFile, BitbucketUriBuilder>emptyMap());
        this.vcsManager = ProjectLevelVcsManager.getInstance(project);

        this.discoveryTask = new BitbucketRemoteDiscoveryTask(
                buildersRef,
                myProject);
    }

    @Override
    public void initComponent() {
        MessageBus messageBus = myProject.getMessageBus();
        messageBus.connect().subscribe(ProjectLevelVcsManager.VCS_CONFIGURATION_CHANGED, this);
    }

    @Override
    public void directoryMappingChanged() {
        synchronized (bitbucketRemoteDiscoveryService) {
            if (discoveryHandle != null) {
                discoveryHandle.cancel(true);
            }
            log.debug("Scheduling discovery of Bitbucket remotes");
            discoveryHandle = bitbucketRemoteDiscoveryService
                    .scheduleWithFixedDelay(discoveryTask, 0, DISCOVERY_DELAY_MINUTES, TimeUnit.MINUTES);
        }
    }

    @Nullable
    @Override
    public BitbucketUriBuilder getBitbucketUriBuilder(VirtualFile file) {
        VirtualFile vcsRoot = vcsManager.getVcsRootFor(file);
        // no vcs root or no registered builder for that root <=> vcs is not Bitbucket
        return buildersRef.get().get(vcsRoot);
    }

    private static class BitbucketRemoteDiscoveryTask implements Runnable {
        private final AtomicReference<Map<VirtualFile, BitbucketUriBuilder>> buildersRef;
        private final GitRepositoriesAnalyzer gitRepositoriesAnalyzer;
        private final HgRepositoriesAnalyzer hgRepositoriesAnalyzer;
        private final String projectName;

        private BitbucketRemoteDiscoveryTask(AtomicReference<Map<VirtualFile, BitbucketUriBuilder>> buildersRef,
                                             Project project) {
            this.projectName = project.getName();
            this.buildersRef = buildersRef;
            this.gitRepositoriesAnalyzer = createGitRepositoriesAnalyzer(project);
            this.hgRepositoriesAnalyzer = createHgRepositoriesAnalyzer(project);
        }

        @Override
        public void run() {
            log.debug(String.format("Started discovery of Bitbucket remotes for project '%s'", projectName));
            try {
                Map<VirtualFile, BitbucketUriBuilder> newBuilders = new HashMap<VirtualFile, BitbucketUriBuilder>();
                if (gitRepositoriesAnalyzer != null) {
                    newBuilders.putAll(collectUriBuilders(gitRepositoriesAnalyzer.discoverBitbucketRemotes()));
                }
                if (hgRepositoriesAnalyzer != null) {
                    newBuilders.putAll(collectUriBuilders(hgRepositoriesAnalyzer.discoverBitbucketRemotes()));
                }
                if (newBuilders.isEmpty()) {
                    log.info(String.format("Discovered no Bitbucket remote repositories for project '%s'", projectName));
                } else {
                    log.info(String.format("Discovered Bitbucket remote repositories for project '%s': %s",
                            projectName, newBuilders.values()));
                }
                buildersRef.set(newBuilders);
            } finally {
                log.debug(String.format("Finished discovery of Bitbucket remotes for project '%s'", projectName));
            }
        }

        private Map<VirtualFile, BitbucketUriBuilder> collectUriBuilders(Map<VirtualFile, BitbucketRemoteInfo> remotesInfos) {
            Maps.filterValues(remotesInfos, Predicates.notNull());
            return Maps.transformEntries(remotesInfos, new Maps.EntryTransformer<VirtualFile, BitbucketRemoteInfo, BitbucketUriBuilder>() {
                @Override
                public BitbucketUriBuilder transformEntry(@Nullable VirtualFile root, BitbucketRemoteInfo bitbucketRemoteInfo) {
                    return bitbucketRemoteInfo.createBitbucketUriBuilder(root);
                }
            });
        }

        @Nullable
        private GitRepositoriesAnalyzer createGitRepositoriesAnalyzer(Project project) {
            try {
                Class.forName("git4idea.commands.Git");

                return new GitRepositoriesAnalyzer(project);
            } catch (ClassNotFoundException e) {
                log.debug("Git seems to be unavailable");
                return null;
            }

        }

        @Nullable
        private HgRepositoriesAnalyzer createHgRepositoriesAnalyzer(Project project) {
            try {
                Class.forName("org.zmlx.hg4idea.HgVcs");

                return new HgRepositoriesAnalyzer(project);
            } catch (ClassNotFoundException e) {
                log.debug("Hg seems to be unavailable");
                return null;
            }

        }
    }
}
