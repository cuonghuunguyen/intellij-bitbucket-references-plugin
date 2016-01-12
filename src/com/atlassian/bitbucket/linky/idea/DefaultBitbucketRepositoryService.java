package com.atlassian.bitbucket.linky.idea;

import com.atlassian.bitbucket.idea.Constants;
import com.atlassian.bitbucket.linky.BitbucketLinky;
import com.atlassian.bitbucket.linky.discovery.BitbucketServerDetector;
import com.atlassian.bitbucket.linky.discovery.VcsRepositoryDiscoverer;
import com.atlassian.bitbucket.linky.discovery.git.GitRemoteAnalyzer;
import com.atlassian.bitbucket.linky.discovery.git.GitRepositoryDiscoverer;
import com.atlassian.bitbucket.linky.discovery.hg.HgRemoteAnalyzer;
import com.atlassian.bitbucket.linky.discovery.hg.HgRepositoryDiscoverer;
import com.atlassian.bitbucket.linky.hosting.DefaultHostingRegistry;
import com.atlassian.bitbucket.linky.hosting.HostingRegistry;
import com.atlassian.bitbucket.linky.repository.BitbucketRepository;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.intellij.openapi.components.AbstractProjectComponent;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vcs.ProjectLevelVcsManager;
import com.intellij.openapi.vcs.VcsListener;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.util.containers.HashMap;
import com.intellij.util.messages.MessageBus;
import git4idea.GitUtil;
import org.jetbrains.annotations.NotNull;
import org.zmlx.hg4idea.util.HgUtil;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static java.lang.String.format;
import static java.util.Collections.emptyMap;
import static java.util.Optional.*;
import static java.util.function.Function.identity;

public class DefaultBitbucketRepositoryService extends AbstractProjectComponent
        implements BitbucketRepositoryService, BitbucketLinkyService, VcsListener {
    private static final Duration DISCOVERY_DELAY = Duration.ofMinutes(10);

    private static final Logger log = Logger.getInstance(Constants.LOGGER_NAME);

    private final BitbucketDiscoveryTask discoveryTask;
    private final AtomicReference<Map<VirtualFile, BitbucketRepository>> repositories;
    private final ProjectLevelVcsManager vcsManager;

    private ScheduledExecutorService discoveryService;

    protected DefaultBitbucketRepositoryService(Project project) {
        super(project);
        this.repositories = new AtomicReference<>(emptyMap());
        this.vcsManager = ProjectLevelVcsManager.getInstance(project);
        this.discoveryTask = new BitbucketDiscoveryTask(project, this::updateRepositories);
    }


    @Override
    public synchronized void directoryMappingChanged() {
        if (discoveryService != null) {
            discoveryService.shutdownNow();
        }

        log.debug("Scheduling Bitbucket discovery");
        discoveryService = createScheduledExecutor();

        discoveryService.scheduleAtFixedRate(discoveryTask, 0, DISCOVERY_DELAY.toMinutes(), TimeUnit.MINUTES);
    }

    @Override
    public Optional<BitbucketLinky> getBitbucketLinky(@NotNull VirtualFile file) {
        return getBitbucketRepository(file).map(identity());
    }

    @Override
    public Optional<BitbucketRepository> getBitbucketRepository() {
        return ofNullable(myProject.getBaseDir())
                .flatMap(this::getBitbucketRepository);
    }

    @Override
    public Optional<BitbucketRepository> getBitbucketRepository(@NotNull VirtualFile file) {
        return ofNullable(vcsManager.getVcsRootFor(file))
                .map(root -> repositories.get().get(root));
    }

    @Override
    public void initComponent() {
        MessageBus messageBus = myProject.getMessageBus();
        messageBus.connect().subscribe(ProjectLevelVcsManager.VCS_CONFIGURATION_CHANGED, this);
    }

    private ScheduledExecutorService createScheduledExecutor() {
        return Executors.newSingleThreadScheduledExecutor(
                new ThreadFactoryBuilder()
                        .setNameFormat("bitbucket-reference-plugin-remote-discoverer-%d")
                        .setDaemon(true)
                        .build());
    }

    private void updateRepositories(Map<VirtualFile, BitbucketRepository> discoveredRepositories) {
        repositories.set(discoveredRepositories);
    }


    private static class BitbucketDiscoveryTask implements Runnable {
        private final Project project;
        private final Consumer<Map<VirtualFile, BitbucketRepository>> discoveryConsumer;
        private final HostingRegistry hostingRegistry;
        private final Optional<VcsRepositoryDiscoverer> hgDiscoverer;
        private final Optional<VcsRepositoryDiscoverer> gitDiscoverer;

        private BitbucketDiscoveryTask(Project project, Consumer<Map<VirtualFile, BitbucketRepository>> discoveryConsumer) {
            this.project = project;
            this.discoveryConsumer = discoveryConsumer;

            this.hostingRegistry = new DefaultHostingRegistry(); // TODO should be service
            this.hgDiscoverer = createHgDiscoverer();
            this.gitDiscoverer = createGitDiscoverer();
        }

        @Override
        public void run() {
            log.debug(format("Started discovery of Bitbucket remotes for project '%s'", project.getName()));

            Map<VirtualFile, BitbucketRepository> discoveredRepositories = new HashMap<>();
            hgDiscoverer.ifPresent(d -> discoveredRepositories.putAll(d.discoverBitbucketRepositories()));
            gitDiscoverer.ifPresent(d -> discoveredRepositories.putAll(d.discoverBitbucketRepositories()));

            log.info(format("Discovered Bitbucket repositories: '%s'", discoveredRepositories));

            discoveryConsumer.accept(discoveredRepositories);
        }

        /**
         * Triggers Hg support depending on Hg plugin availability
         */
        private Optional<VcsRepositoryDiscoverer> createHgDiscoverer() {
            try {
                Class.forName("org.zmlx.hg4idea.HgVcs");

                return of(new HgRepositoryDiscoverer(
                        HgUtil.getRepositoryManager(project),
                        new HgRemoteAnalyzer(hostingRegistry)));
            } catch (ClassNotFoundException e) {
                log.debug("Hg seems to be unavailable");
                return empty();
            }
        }

        /**
         * Triggers Git support depending on Git plugin availability
         */
        private Optional<VcsRepositoryDiscoverer> createGitDiscoverer() {
            try {
                Class.forName("git4idea.commands.Git");

                BitbucketServerDetector serverDetector = new BitbucketServerDetector(hostingRegistry);
                return of(new GitRepositoryDiscoverer(
                        GitUtil.getRepositoryManager(project),
                        new GitRemoteAnalyzer(hostingRegistry, serverDetector)));
            } catch (ClassNotFoundException e) {
                log.debug("Git seems to be unavailable");
                return empty();
            }
        }
    }
}
