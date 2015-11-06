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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

public class BitbucketUriBuilderProviderComponent extends AbstractProjectComponent
        implements BitbucketUriBuilderProvider, VcsListener {
    private static final Logger log = Logger.getInstance(Constants.LOGGER_NAME);

    private final AtomicReference<Map<VirtualFile, BitbucketUriBuilder>> buildersRef;
    private final HgRepositoriesAnalyzer hgRepositoriesAnalyzer;
    private final GitRepositoriesAnalyzer gitRepositoriesAnalyzer;
    private final ProjectLevelVcsManager vcsManager;
    private final ExecutorService vcsUpdaterService;

    protected BitbucketUriBuilderProviderComponent(Project project) {
        super(project);
        this.buildersRef = new AtomicReference<Map<VirtualFile, BitbucketUriBuilder>>(Collections.<VirtualFile, BitbucketUriBuilder>emptyMap());
        this.hgRepositoriesAnalyzer = new HgRepositoriesAnalyzer(project);
        this.gitRepositoriesAnalyzer = new GitRepositoriesAnalyzer(project);
        this.vcsManager = ProjectLevelVcsManager.getInstance(project);
        this.vcsUpdaterService = Executors.newSingleThreadExecutor(
                new ThreadFactoryBuilder()
                        .setNameFormat("bitbucket-reference-plugin-vcs-listener-%d")
                        .setDaemon(true)
                        .build()
        );
    }

    @Override
    public void initComponent() {
        MessageBus messageBus = myProject.getMessageBus();
        messageBus.connect().subscribe(ProjectLevelVcsManager.VCS_CONFIGURATION_CHANGED, this);
    }

    @Override
    public void directoryMappingChanged() {
        log.debug("Scheduled discovery of Bitbucket remotes");
        vcsUpdaterService.submit(new Runnable() {
            @Override
            public void run() {
                Map<VirtualFile, BitbucketUriBuilder> newBuilders = new HashMap<VirtualFile, BitbucketUriBuilder>();
                newBuilders.putAll(collectUriBuilders(hgRepositoriesAnalyzer.discoverBitbucketRemotes()));
                newBuilders.putAll(collectUriBuilders(gitRepositoriesAnalyzer.discoverBitbucketRemotes()));
                if (newBuilders.isEmpty()) {
                    log.info("Discovered no Bitbucket remote repositories for the project");
                } else {
                    log.info(String.format("Discovered Bitbucket remote repositories for the project: %s", newBuilders.values()));
                }
                buildersRef.set(newBuilders);
            }
        });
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
    @Override
    public BitbucketUriBuilder getBitbucketUriBuilder(VirtualFile file) {
        VirtualFile vcsRoot = vcsManager.getVcsRootFor(file);
        // no vcs root or no registered builder for that root <=> vcs is not Bitbucket
        return buildersRef.get().get(vcsRoot);
    }
}
